#version 150

uniform sampler2D Sampler0;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

void main() {
    vec4 surface = texture(Sampler0, texCoord0);
    if (surface.a < 0.1) discard;
    fragColor = vec4(vec3(dot(surface.rgb, vec3(0.299, 0.587, 0.114))), surface.a * vertexColor.a);
}
