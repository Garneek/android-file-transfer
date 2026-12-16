from server.config import get_config
import base64
import os
import random

from server import config
from PIL import Image
import pathlib

IMAGE_THUMBNAIL_SIZE = 128
IMAGE_THUMBNAIL_Q = 75
class ImageT:
	def __init__(self):
		pass

	def is_this(self, ext:str) -> bool:
		return ext in [".png", "bmp", "jpg", "webp", "jpeg"]

	def thumbnail(self, path, saveTo):
		with Image.open(path) as im:
			im.thumbnail((IMAGE_THUMBNAIL_SIZE, IMAGE_THUMBNAIL_SIZE))
			im = im.convert('RGB')
			im.save(saveTo, format="jpeg", optimize=True, quality=IMAGE_THUMBNAIL_Q)


thumbnailers = [ImageT()]

def thumbnail(thpath, fid):
	ext = pathlib.Path(thpath).suffix

	for t in thumbnailers:
		if t.is_this(ext):
			t.thumbnail(thpath, f"{get_config()["thumbnail_path"]}/{fid}")
