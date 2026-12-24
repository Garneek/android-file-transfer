import logging
import threading
from time import sleep
import shutil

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
        {"vf":"scale=480:-2", "b:v": "128k"},
    ).execute()
    shutil.move(saveTo + ".mp4", saveTo)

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
    shutil.move(saveTo + ".opus", saveTo)

thumbnailers = [ImageT(), VideoT(), AudioT()]

def thumbnail_internal(thpath, fid):
  ext = pathlib.Path(thpath).suffix

  for t in thumbnailers:
    if t.is_this(ext):
      t.thumbnail(thpath, f"{get_config()["thumbnail_path"]}/{fid}")

thumbnail_queue = []

def thumbnail_thread(): 
  global thumbnail_queue
  logging.info("Thumbnail thread started")
  started = True
  received = False
  while True:
    if (len(thumbnail_queue) > 0):
      item = thumbnail_queue.pop()
      try:
        thumbnail_internal(item[0], item[1])
      except:
        pass

      if not received:
        received = True

      l = len(thumbnail_queue)
      if started and l % 10 == 0:
        logging.info(f"Thumbnail queue has {l} items")

    else:
      if started and received:
        started = False
        logging.info("Finished thumbnailing files")
      sleep(0.25)

def thumbnail(thpath, fid):
  global thumbnail_queue
  thumbnail_queue.append((thpath, fid))

def start_thumbnail_thread():
  t = threading.Thread(target = thumbnail_thread)
  t.start()
