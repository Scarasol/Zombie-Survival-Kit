#version 150

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform float DepthSlope;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

void main() {
    float depth = texelFetch(Sampler1, ivec2(gl_FragCoord.xy), 0).r;
    float z = gl_FragCoord.z;
    // Allow for packed chunk vertices and depth quantization at the same surface.
    float tolerance = 0.04 * (1.0 - z) * (1.0 - z) + DepthSlope * fwidth(z) + 0.00000018;
    if (depth >= 1.0 || abs(depth - z) > tolerance) discard;
    if (vertexColor.g > 0.5) {
        if (vertexColor.b > 0.5 && texture(Sampler0, texCoord0).a < 0.1) discard;
        // The world's cutout pass already resolved flame animation, alpha, and intersecting quads.
        fragColor = vec4(0.0, vertexColor.r, 0.0, 1.0);
    } else {
        vec4 mask = texture(Sampler0, texCoord0);
        if (mask.a < 0.1) discard;
        fragColor = vec4(mask.r * vertexColor.r, 0.0, 0.0, 1.0);
    }
}
