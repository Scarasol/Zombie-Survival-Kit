#version 150
uniform sampler2D Sampler0;
in vec2 texCoord0;
in vec4 vertexColor;
out vec4 fragColor;

void main() {
    vec4 sprite = texture(Sampler0, texCoord0);
    if (sprite.a < 0.1) discard;
    float heat = mix(sprite.r, 1.0, vertexColor.g);
    fragColor = vec4(vec3(dot(sprite.rgb, vec3(0.299, 0.587, 0.114))), heat * sprite.a * vertexColor.a);
}
