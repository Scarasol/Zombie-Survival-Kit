#version 150

uniform sampler2D Sampler0;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

void main() {
    vec4 surface = texture(Sampler0, texCoord0);
    bool flash = vertexColor.g < 0.5;
    if (surface.a < (flash ? 0.01 : 0.1)) discard;
    float detail = dot(surface.rgb, vec3(0.299, 0.587, 0.114));
    // Ordinary held materials are grayscale. G/B distinguish the two gun materials.
    fragColor = vec4(detail, flash ? 0.0 : 1.0, flash ? 1.0 : 0.0, surface.a * vertexColor.a);
}
