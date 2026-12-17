"""Exercise real acoustic decoding with synthetic Mandarin. No driver data."""
import audioop
import json
import re
from pathlib import Path
from piper import PiperVoice, SynthesisConfig
from vosk import Model, KaldiRecognizer

tts = PiperVoice.load("zh_CN-huayan-medium.onnx")
model = Model("vosk-model-small-cn-0.22")
source = next(Path("voice/src").rglob("VoiceCommands.kt")).read_text(encoding="utf-8")
def quoted(line):
    return re.findall(r'"([^"]+)"', next(s for s in source.splitlines() if line in s))

wake = quoted("val wakeWords")
launch = quoted("DIPLAY(")
sounds = re.compile(quoted("val diPlaySounds")[0])
passed = True
for phrase in ["你好小派打开投屏", "你好小派打开车联", "你好小派打开迪派", "你好小派打开高德地图"]:
    samples = b"".join(chunk.audio_int16_bytes for chunk in tts.synthesize(phrase, syn_config=SynthesisConfig(length_scale=1.15, noise_scale=0.0, noise_w_scale=0.0)))
    pcm, _ = audioop.ratecv(samples, 2, 1, tts.config.sample_rate, 16000, None)
    rec = KaldiRecognizer(model, 16000)
    rec.AcceptWaveform(pcm)
    heard = json.loads(rec.FinalResult())["text"].replace(" ", "")
    ok = any(heard == w + app for w in wake for app in launch)
    ok = ok or any(heard.startswith(w) and sounds.fullmatch(heard[len(w):]) is not None for w in wake)
    print(phrase, "=>", heard, "DIPLAY", ok)
    if phrase.endswith("地图"):
        assert not ok and any(heard == w + app for w in wake for app in quoted("MAP("))
    else:
        passed &= ok
assert passed, "Some synthetic launch phrases failed"




