# PixelMachine startup movie

`render.py` draws and scores the Steam startup movies in `app/src/main/assets/steam-startup/`: pixels drop into the letter P, its core lights and the name slides out. Picture and sound both come from the same timings, so changing one keeps them in step. The commands are at the top of the script.

Keep the movies at 1280x720 in VP8 and Opus: Steam decodes them in software while it is starting. The file names keep DroidDeck's because saved settings refer to them.
