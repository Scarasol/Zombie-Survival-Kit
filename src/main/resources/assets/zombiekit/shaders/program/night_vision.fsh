#version 150

uniform sampler2D DiffuseSampler;
uniform float Time;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    float luma = dot(texture(DiffuseSampler, texCoord).rgb, vec3(0.28, 0.62, 0.10));
    vec2 lens = texCoord * 2.0 - 1.0;
    float value = 1.025 * pow(luma, 0.67) * (1.0 - 0.10 * dot(lens, lens));
    // Concentrate the extra gain in the shadows so lit stone keeps its contrast.
    value += (30.0 / 255.0) * (1.0 - exp(-value * 255.0 / 15.0)) * exp(-pow(value * 5.0, 1.6));

    vec3 seed = fract(vec3(gl_FragCoord.xy, floor(Time * 24.0)) * vec3(0.1031, 0.1030, 0.0973));
    seed += dot(seed, seed.yzx + 33.33);
    float grain = fract((seed.x + seed.y) * seed.z) - 0.5;
    float scan = sin(6.2831853 * (gl_FragCoord.y / 30.0 - Time));
    value += (grain * mix(9.0, 2.0, luma) + 2.5 * scan) / 255.0;
    fragColor = vec4(value * vec3(0.92, 1.0, 1.018), 1.0);
}
