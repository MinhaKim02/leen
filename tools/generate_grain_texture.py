# 검은 모래 표면 질감 생성기 (레퍼런스: 처음 받은 PPT 표지의 검은 모래 사진)
# 아주 어두운 바탕 위에, 흐릿한 작은 모래알(어둡고 촘촘함) + 드문드문 반짝이는 알갱이(밝고 성김)를 뿌린다.
# 무늬나 물결은 없다. FFT 블러라 결과는 이음새 없이 반복(타일) 가능.
import sys
import numpy as np
from PIL import Image
S = 1024
rng = np.random.default_rng(5)
fy = np.fft.fftfreq(S)[:, None]; fx = np.fft.fftfreq(S)[None, :]

def blur(a, r):
    return np.real(np.fft.ifft2(np.fft.fft2(a) * np.exp(-2 * (np.pi * r) ** 2 * (fx ** 2 + fy ** 2)))).astype(np.float32)

# 알갱이 밀도가 곳곳마다 다르게 (실제 모래처럼 뭉친 곳, 성긴 곳)
mask = blur(rng.standard_normal((S, S)).astype(np.float32), 50)
mask = np.clip(1 + (mask - mask.mean()) / mask.std() * .25, .5, 1.6)

def specks(density, radius, lo, hi):
    pts = (rng.random((S, S)) < density * mask) * rng.uniform(lo, hi, (S, S))
    peak = 1 / (2 * np.pi * radius ** 2)            # 블러 후 최고 밝기를 lo~hi로 맞춤
    return blur(pts.astype(np.float32), radius) / peak

v = np.full((S, S), 3.0, np.float32)
v += blur(rng.standard_normal((S, S)).astype(np.float32), 60) * 40   # 아주 완만한 명암 차 (무늬 아님)
v += specks(.20, 1.0, 2, 8)       # 촘촘하고 흐릿한 모래알 (표면 느낌)
v += specks(.008, 1.2, 10, 30)    # 중간 알갱이
v += specks(.00028, 1.6, 60, 170)  # 반짝이는 알갱이
v += specks(.00003, 1.5, 130, 210)
v += rng.standard_normal((S, S)) * 1.0                                # 필름 그레인
Image.fromarray(np.clip(v, 0, 255).astype(np.uint8)).convert('RGB').save(
    sys.argv[1] if len(sys.argv) > 1 else 'grain.jpg', quality=88)
print(v.mean(), np.percentile(v, [50, 90, 99, 99.9]))
