#version 150

uniform sampler2D DiffuseSampler;
uniform int ScopeMonochrome;
uniform sampler2D WorldDepth;
uniform sampler2D SurfaceMask;
uniform sampler2D HandDepth;
uniform sampler2D HeldHeat;
uniform sampler2D HeldDepth;
uniform float HasHeldHeat;
uniform float HasHandDepth;
uniform float Time;
uniform vec4 ThermalSky;
uniform float Daylight;
uniform float ShaderPack;
uniform sampler2D HeatAtlas;
uniform sampler2D HeatDirectory;
uniform mat4 InverseViewProjection;
uniform vec3 CameraInSection;
uniform vec3 CenterSlot;
uniform sampler2D ThermalEntitySampler;
uniform sampler2D ParticleVeil;
uniform float HasParticleVeil;

in vec2 texCoord;
out vec4 fragColor;

float luma(vec3 rgb) {
    return dot(rgb, vec3(0.299, 0.587, 0.114));
}

// 从世界深度还原可见表面，朝表面内侧取样，避免方块边界取到空气。
float surfaceHeat() {
    float depth = texture(WorldDepth, texCoord).r;
    if (depth >= 1.0) return 0.0;
    vec4 point = InverseViewProjection * vec4(texCoord * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    if (point.w <= 0.0) return 0.0;
    vec3 relative = point.xyz / point.w;
    // Depth quantization and the inverse transform both lose precision at range.
    // Only bias the axis normal to the hit face, so edge texels stay in their own block.
    vec3 normal = abs(cross(dFdx(relative), dFdy(relative)));
    vec3 axis = step(max(normal.yzx, normal.zxy), normal);
    float bias = 8.0 * abs(InverseViewProjection[2].w / point.w) / 16777215.0;
    vec3 uncertainty = 0.003 + abs(relative) * bias;
    if (ShaderPack > 0.5) {
        // The pack can jitter its depth samples by half a pixel in either direction.
        vec2 size = vec2(textureSize(WorldDepth, 0));
        uncertainty += (abs(InverseViewProjection[0].xyz) / size.x
                      + abs(InverseViewProjection[1].xyz) / size.y) / point.w;
    }
    vec3 inset = sign(relative) * min(vec3(0.35), uncertainty);
    vec3 voxel = floor(CameraInSection + relative + axis * inset);
    vec3 section = floor(voxel / 16.0);
    ivec2 size = textureSize(HeatDirectory, 0);
    int grid = size.x;
    int layer = int(CenterSlot.y + section.y);
    if (any(greaterThan(abs(section.xz), vec2(grid / 2))) || layer < 0 || layer >= size.y / grid) return 0.0;
    ivec2 column = ivec2(mod(CenterSlot.xz + section.xz, float(grid)));
    ivec3 entry = ivec3(round(texelFetch(HeatDirectory, ivec2(column.x, layer * grid + column.y), 0).rgb * 255.0));
    int tile = entry.r + 256 * entry.g + 65536 * entry.b - 1;
    if (tile < 0) return 0.0;
    int columns = textureSize(HeatAtlas, 0).x / 64;
    ivec3 local = ivec3(mod(voxel, 16.0));
    ivec2 pixel = ivec2((tile % columns) * 64 + local.z * 4 + local.x / 4, (tile / columns) * 16 + local.y);
    return texelFetch(HeatAtlas, pixel, 0)[local.x % 4];
}

float skyGray(float detail) {
    if (ThermalSky.w < 0.5) return 28.0 / 255.0;
    vec4 farPoint = InverseViewProjection * vec4(texCoord * 2.0 - 1.0, 1.0, 1.0);
    vec3 ray = normalize(farPoint.xyz);
    float background = mix(45.0, 30.0, smoothstep(0.0, 0.8, ray.y)) + 20.0 * Daylight;
    // The vanilla solar quad rotates around Z in world space. Use the displayed
    // sprite's brightness for its shape and keep the boost above the horizon.
    float alignment = dot(ray.xy, ThermalSky.xy);
    float sun = smoothstep(0.993, 0.996, alignment) * smoothstep(0.48, 0.64, detail)
              * smoothstep(-0.02, 0.04, ray.y) * ThermalSky.z;
    return mix(background, 186.0, sun) / 255.0;
}

void main() {
    vec3 scene = texture(DiffuseSampler, texCoord).rgb;
    if (ScopeMonochrome != 0) {
        // The scene already has thermal luminance. Preserve the intensity of illuminated reticle pixels.
        fragColor = vec4(vec3(max(scene.r, max(scene.g, scene.b))), 1.0);
        return;
    }
    float detail = luma(scene);
    float handZ = texture(HandDepth, texCoord).r;
    bool foreground = HasHandDepth > 0.5 && handZ < 1.0;
    float ambientDetail = detail;
    if (!foreground && ShaderPack > 0.5) {
        // Pack output already includes exposure. Lift shadows before applying the thermal day/night range.
        ambientDetail = (detail + 0.025) / (detail + mix(0.20, 0.45, Daylight));
    }
    float gray = mix(25.0 + 18.0 * Daylight, 72.0 + 28.0 * Daylight, ambientDetail) / 255.0;
    if (!foreground) {
        if (texture(WorldDepth, texCoord).r >= 1.0) gray = skyGray(detail);
        vec2 surface = texture(SurfaceMask, texCoord).rg;
        float heat = max(surfaceHeat(), max(surface.r, surface.g));
        float hotGray = mix(126.0, 180.0, detail) / 255.0;
        gray = mix(gray, hotGray, heat);

        vec4 entity = texture(ThermalEntitySampler, texCoord);
        float bodyGray = mix(132.0, 174.0, luma(entity.rgb)) / 255.0;
        gray = mix(gray, bodyGray, entity.a);
        if (HasParticleVeil > 0.5) {
            vec4 veil = texture(ParticleVeil, texCoord);
            gray = mix(gray, (100.0 + 28.0 * luma(veil.rgb)) / 255.0, 0.30 * veil.a);
        }
    }
    if (HasHandDepth > 0.5 && HasHeldHeat > 0.5) {
        vec4 item = texture(HeldHeat, texCoord);
        float itemZ = texture(HeldDepth, texCoord).r;
        if (item.a > 0.0 && itemZ < 1.0 && itemZ <= handZ + 0.000002) {
            if (item.b - item.g > 0.99) {
                // Translucent muzzle flashes do not write hand depth outside the gun.
                gray = mix(gray, mix(215.0, 250.0, item.r) / 255.0, item.a);
            } else if (foreground && item.g - item.b > 0.99) {
                float heat = item.a * (2.0 - item.a);
                gray = mix(gray, mix(198.0, 224.0, item.r) / 255.0, heat);
            } else if (foreground) {
                gray = mix(gray, mix(126.0, 180.0, luma(item.rgb)) / 255.0, item.a);
            }
        }
    }
    float scan = sin(6.2831853 * (gl_FragCoord.y / 30.0 - Time));
    fragColor = vec4(vec3(gray + scan * (2.5 / 255.0)), 1.0);
}
