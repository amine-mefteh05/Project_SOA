# -*- coding: utf-8 -*-
"""Génère la voix (edge-tts) phrase par phrase et mesure les durées -> timings.json."""
import asyncio, json, os, subprocess, sys, wave
import edge_tts
import imageio_ffmpeg
from narration import SCENES, VOICE

WORK = sys.argv[1]
RATE = sys.argv[2] if len(sys.argv) > 2 else "+0%"
FFMPEG = imageio_ffmpeg.get_ffmpeg_exe()
os.makedirs(os.path.join(WORK, "audio"), exist_ok=True)


async def synth(text, voice, mp3):
    for attempt in range(4):
        try:
            await edge_tts.Communicate(text, voice, rate=RATE).save(mp3)
            if os.path.getsize(mp3) > 1000:
                return
        except Exception as e:  # réseau : on réessaie
            print("retry", mp3, e)
        await asyncio.sleep(2)
    raise RuntimeError("TTS impossible : " + mp3)


def to_wav(mp3, wav):
    # 48 kHz mono, silence de fin de MP3 rogné (areverse + silenceremove des deux côtés)
    flt = ("silenceremove=start_periods=1:start_threshold=-50dB,areverse,"
           "silenceremove=start_periods=1:start_threshold=-50dB,areverse")
    subprocess.run([FFMPEG, "-y", "-loglevel", "error", "-i", mp3, "-af", flt,
                    "-ar", "48000", "-ac", "1", wav], check=True)
    with wave.open(wav) as w:
        return w.getnframes() / w.getframerate()


async def main():
    jobs = []
    for sc in SCENES:
        voice = VOICE
        for i, (sub, say) in enumerate(sc["sentences"]):
            jobs.append((sc["id"], i, say or sub, voice))
    sem = asyncio.Semaphore(4)

    async def run(job):
        sid, i, text, voice = job
        mp3 = os.path.join(WORK, "audio", f"{sid}_{i:02d}.mp3")
        async with sem:
            await synth(text, voice, mp3)

    await asyncio.gather(*(run(j) for j in jobs))
    timings = {}
    for sid, i, text, voice in jobs:
        mp3 = os.path.join(WORK, "audio", f"{sid}_{i:02d}.mp3")
        wav = mp3[:-4] + ".wav"
        timings.setdefault(sid, []).append(round(to_wav(mp3, wav), 3))
    with open(os.path.join(WORK, "timings.json"), "w", encoding="utf-8") as f:
        json.dump(timings, f, indent=1)
    total = sum(sum(v) for v in timings.values())
    print("voix totale (s):", round(total, 1))


asyncio.run(main())
