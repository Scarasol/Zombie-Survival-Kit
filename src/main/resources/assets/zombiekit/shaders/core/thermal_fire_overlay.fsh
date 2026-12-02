#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;

in vec4 vertexColor;
in vec2 texCoord0;
out vec4 fragColor;

void main() {
    vec4 fire = texture(Sampler0, texCoord0) * vertexColor;
    if (fire.a < 0.1) discard;
    float detail = dot(fire.rgb, vec3(0.299, 0.587, 0.114));
    fragColor = vec4(vec3(mix(175.0, 235.0, detail) / 255.0), fire.a) * ColorModulator;
}
