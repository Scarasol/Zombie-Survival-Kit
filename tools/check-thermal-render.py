"""Run with ModernGL, Pillow and the Minecraft 1.20.1 client jar as the sole argument."""
import io
import json
import struct
import sys
from pathlib import Path
from zipfile import ZipFile

import moderngl
from PIL import Image


assets = Path(__file__).resolve().parents[1] / "src/main/resources/assets/zombiekit"
size = (16, 16)
ctx = moderngl.create_standalone_context()
client = ZipFile(sys.argv[1])
units = {}


def quad(program, coords):
    data = ctx.buffer(struct.pack(f"{len(coords)}f", *coords))
    return ctx.vertex_array(program, [(data, "2f", "Position")])


def bind(name, components, data):
    tex = ctx.texture(size, components, data)
    tex.filter = (moderngl.NEAREST, moderngl.NEAREST)
    tex.use(units[name])
    return tex


def render():
    output.use()
    for name, tex in inputs.items():
        tex.use(units[name])
    screen.render(moderngl.TRIANGLE_STRIP)
    return output.read(components=1)


programs = assets / "shaders/program"
post = ctx.program(vertex_shader=(programs / "thermal.vsh").read_text(),
                   fragment_shader=(programs / "thermal.fsh").read_text(encoding="utf-8"))
screen = quad(post, [0, 0, 16, 0, 0, 16, 16, 16])
post["ProjMat"].value = (0.125, 0, 0, 0, 0, 0.125, 0, 0, 0, 0, 1, 0, -1, -1, 0, 1)
post["OutSize"].value = size
post["InverseViewProjection"].value = (1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1)
post["CameraInSection"].value = (8, 8, 8)
for unit, sampler in enumerate(json.loads((programs / "thermal.json").read_text())["samplers"]):
    name = sampler["name"]
    post[name].value = units[name] = unit

output = ctx.simple_framebuffer(size)
surface = ctx.texture(size, 4)
mask_target = ctx.framebuffer([surface])
ramp = bytes([v for v in range(0, 256, 17)] * 16)
inputs = {
    "DiffuseSampler": bind("DiffuseSampler", 3, b"".join(bytes([v]) * 3 for v in ramp)),
    "HandDepth": bind("HandDepth", 1, bytes([255]) * 256),
    "HeldDepth": bind("HeldDepth", 1, bytes([255]) * 256),
    "HeldHeat": bind("HeldHeat", 4, bytes(1024)),
    "WorldDepth": bind("WorldDepth", 1, bytes([128]) * 256),
    "ThermalEntitySampler": bind("ThermalEntitySampler", 4, bytes(1024)),
    "ParticleVeil": bind("ParticleVeil", 4, bytes(1024)),
    "HeatAtlas": ctx.texture((64, 16), 4, bytes(4096)),
    "HeatDirectory": ctx.texture((1, 1), 4, bytes([1, 0, 0, 0])),
    "SurfaceMask": surface,
}
mask_target.clear()
cold = render()
assert 20 <= min(cold) < 32 and max(cold) <= 75
assert list(cold[:16]) == sorted(set(cold[:16])) and cold[3] - cold[0] >= 8
post["Daylight"].value = 0.5
twilight = render()
post["Daylight"].value = 1
day = render()
assert all(n < t < d and 18 <= d - n <= 28 for n, t, d in zip(cold, twilight, day))
post["Daylight"].value = 0
post["Time"].value = 0.5
scan = render()
assert 0 < max(abs(a - b) for a, b in zip(cold, scan)) <= 5
post["Time"].value = 0
inputs["HeatAtlas"].write(bytes([255]) * 4096)
hot = render()
post["Daylight"].value = 1
assert render() == hot
post["Daylight"].value = 0
assert min(hot) > max(cold) and 50 <= max(hot) - min(hot) and max(hot) <= 183
inputs["ThermalEntitySampler"].write(b"".join(bytes((v, v, v, 255)) for v in ramp))
body = render()
post["HasParticleVeil"].value = 1
assert render() == body
inputs["ParticleVeil"].write(bytes((128, 128, 128, 255)) * 256)
assert all(c < smoked < bare for c, smoked, bare in zip(cold, render(), body))
assert min(body) > max(cold) and 40 <= max(body) - min(body) and max(body) < 205
post["HasHandDepth"].value = 1
inputs["HandDepth"].write(bytes([128]) * 256)
assert render() == cold
post["HasHeldHeat"].value = 1
inputs["HeldHeat"].write(bytes([255]) * 1024)
assert render() == cold
inputs["HeldDepth"].write(bytes([128]) * 256)
assert min(render()) > max(cold)
post["HasHeldHeat"].value = 0
post["HasParticleVeil"].value = 0
print(f"Gray ranges: cold {min(cold)}..{max(cold)}, full heat {min(hot)}..{max(hot)}, "
      f"body {min(body)}..{max(body)}. Foreground occludes both heat inputs.")

inputs["HeatAtlas"].write(bytes(4096))
inputs["ThermalEntitySampler"].write(bytes(1024))
inputs["DiffuseSampler"].write(bytes([40]) * 768)
post["HasHandDepth"].value = 0
background = render()
cutout = ctx.program(vertex_shader="""#version 150
in vec2 Position;
out vec2 texCoord0;
out vec4 vertexColor;
void main() {
    gl_Position = vec4(Position, 0, 1);
    texCoord0 = Position * 0.5 + 0.5;
    vertexColor = vec4(1);
}""", fragment_shader=client.read("assets/minecraft/shaders/core/position_tex_color.fsh").decode())
cutout["ColorModulator"].value = (1, 1, 1, 1)
mesh = quad(cutout, [-1, -1, 1, -1, -1, 1, 1, 1])
world_z = ctx.depth_texture(size)
world_z.compare_func = ""
world = ctx.framebuffer([inputs["DiffuseSampler"]], world_z)
surface_program = ctx.program(vertex_shader="""#version 150
in vec2 Position;
out vec2 texCoord0;
out vec4 vertexColor;
void main() {
    gl_Position = vec4(Position, 0, 1);
    texCoord0 = Position * 0.5 + 0.5;
    vertexColor = vec4(1, 1, 0, 1);
}""", fragment_shader=(assets / "shaders/core/thermal_surface.fsh").read_text())
surface_program["Sampler1"].value = 1
flame = quad(surface_program, [-1, -1, 1, -1, -1, 1, 1, 1])
sprites = json.loads((assets / "thermal/surface_blocks.json").read_text())["emitting_sprites"]
for sprite in sprites:
    namespace, path = sprite.split(":")
    image = Image.open(io.BytesIO(client.read(f"assets/{namespace}/textures/{path}.png"))).convert("RGBA")
    frames = []
    for frame in (0, 1, 7):
        pixels = image.crop((0, frame * 16, 16, (frame + 1) * 16))
        tex = ctx.texture(size, 4, pixels.tobytes())
        tex.filter = (moderngl.NEAREST, moderngl.NEAREST)
        tex.use(0)
        world.use()
        world.clear(*(3 * [40 / 255]), depth=1)
        ctx.enable(moderngl.DEPTH_TEST)
        mesh.render(moderngl.TRIANGLE_STRIP)
        ctx.disable(moderngl.DEPTH_TEST)
        mask_target.use()
        mask_target.clear()
        world_z.use(1)
        flame.render(moderngl.TRIANGLE_STRIP)
        result = render()
        for value, cold_value, alpha in zip(result, background, pixels.getchannel("A").tobytes()):
            assert (value > cold_value) == (alpha >= 26), (sprite, frame, value, alpha)
        frames.append(result)
        tex.release()
    assert len(set(frames)) == 3
    print(f"{sprite}: frames 0, 1, 7 match coverage and change.")
