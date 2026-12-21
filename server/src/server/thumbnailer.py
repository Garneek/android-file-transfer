from server.config import get_config
import base64
import os
import random
from ffmpeg import FFmpeg


from server import config
from PIL import Image
import pathlib


IMAGE_THUMBNAIL_SIZE = 128
IMAGE_THUMBNAIL_Q = 75
class ImageT:
  def __init__(self):
    pass

  def is_this(self, ext:str) -> bool:
    return ext in [".png", ".bmp", ".jpg", ".webp", ".jpeg"]

  def thumbnail(self, path, saveTo):
    try:
      with Image.open(path) as im:
        im.thumbnail((IMAGE_THUMBNAIL_SIZE, IMAGE_THUMBNAIL_SIZE))
        im = im.convert('RGB')
        im.save(saveTo, format="jpeg", optimize=True, quality=IMAGE_THUMBNAIL_Q)
    except:
      pass

class VideoT:
  def __init__(self):
    pass

  def is_this(self, ext:str) -> bool:
    return ext in [".webm", ".mp4", ".mkv"]

  def thumbnail(self, path, saveTo):
    ext = pathlib.Path(path).suffix
    FFmpeg().input(path).option("t", "10").output(
        saveTo + ".mp4",
        {"vf":"scale=480:-1", "b:v": "128k"},
    ).execute()
    pathlib.Path(saveTo + ".mp4").move(saveTo)

class AudioT:
  def __init__(self):
    pass

  def is_this(self, ext:str) -> bool:
    return ext in [".mp3", ".opus", ".wav", ".flac", ".aac", ".ogg"]

  def thumbnail(self, path, saveTo):
    ext = pathlib.Path(path).suffix
    FFmpeg().input(path).option("t", "10").output(
        saveTo + ".opus",
        {"b:a": "128k"},
    ).execute()
    pathlib.Path(saveTo + ".opus").move(saveTo)


thumbnailers = [ImageT(), VideoT(), AudioT()]

def thumbnail(thpath, fid):
  ext = pathlib.Path(thpath).suffix

  for t in thumbnailers:
    if t.is_this(ext):
      t.thumbnail(thpath, f"{get_config()["thumbnail_path"]}/{fid}")
