#version 150
uniform sampler2D Sampler0;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

void main() {
    vec4 sprite = texture(Sampler0, texCoord0);
    if (sprite.a < 0.1) discard;
    float heat = mix(sprite.r, 1.0, vertexColor.g);
    fragColor = vec4(sprite.rgb, heat * sprite.a * vertexColor.a);
}
