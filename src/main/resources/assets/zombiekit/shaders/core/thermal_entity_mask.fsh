#version 150

uniform sampler2D Sampler0;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

void main() {
    vec4 mask = texture(Sampler0, texCoord0);
    if (mask.a < 0.1) discard;
    fragColor = vec4(vec3(mask.g), mask.r * mask.a * vertexColor.a);
}
