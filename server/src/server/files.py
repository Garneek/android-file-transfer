from server.common import get_random_string
from server import db_operations
import base64
from hashlib import md5
import math
import os

from server import common, config, database
from server import thumbnailer
from server.config import get_config

def list_files_recursive(path='.'):
    return [os.path.join(dirpath,f) for (dirpath, _, filenames) in os.walk(path) for f in filenames]

def register_new_file(path):
	wd = config.get_config()["work_directory"]
	wdpath = os.path.join(wd, path)
	size = os.path.getsize(wdpath)

	chunk_size = config.get_config()["chunk_size"] if size < 1024**3 else config.get_config()["big_file_chunk_size"]
	chunk_n = math.ceil(size / chunk_size)

	fid = get_random_string(16)

	conn = database.get_conn()
	conn.cursor().execute(
		"""INSERT INTO file 
		(id, name, size, chunk_n, chunk_size, is_ready, date_ready) 
		VALUES
		(?, ?, ?, ?, ?, ?, ?)""",
		[fid, path, size, chunk_n, chunk_size, 0, common.get_not_ready_date()]
	)
	conn.commit()

	f = open(wdpath, "rb")
	for i in range(chunk_n):
		bt = f.read(chunk_size)
		hs = base64.urlsafe_b64encode(
			md5(
				bytearray(bt) + 
				path.encode("utf-8") + 
				str(chunk_size * i).encode("utf-8")
			).digest()
		).decode("utf-8")

		conn.cursor().execute(
			"""INSERT INTO chunk 
			(hash, fid, size, offset, is_downloaded)
			VALUES 
			(?, ?, ?, ?, ?)
			""",
			[hs, fid, len(bt), i * chunk_size, 1]
		)

	conn.commit()
	conn.cursor().execute(
		"UPDATE file SET is_ready = 1, date_ready = ? WHERE id = ?",
		[common.get_current_date(), fid]
	)
	conn.commit()
	try:
		thumbnailer.thumbnail(wdpath, fid)
	except:
		pass

def find_new_files():
	path = config.get_config()["work_directory"]
	files = list_files_recursive(path)
	files = [x[len(path) + 1:] for x in files]

	names = database.get_conn().cursor().execute(
		"SELECT name FROM file"
	).fetchall()
	names = [x[0] for x in names]

	files = list(filter(lambda x: x not in names, files))

	for file in files:
		register_new_file(file)


def get_chunk_bytes(chunk_hash) -> bytes|None:
	d = db_operations.get_chunk_data(chunk_hash)
	if d is None:
		return None

	fname, offset, size, _ = d

	b = None
	path = os.path.join(config.get_config()["work_directory"], fname)
	with open(path, "rb") as f:
		f.seek(offset)
		b = f.read(size)

	return b

def try_fill_file(chunk_hash: str, data: bytes) -> int|None:
	d = db_operations.get_chunk_data(chunk_hash, downloaded=False)
	if d is None:
		d = db_operations.get_chunk_data(chunk_hash)
		if d is None:
			print("NO CHUNK")
			return 404
		else:
			return None

	fname, offset, _, fid = d
	hs = base64.urlsafe_b64encode(
		md5(
			bytearray(data) + 
			fname.encode("utf-8") + 
			str(offset).encode("utf-8")
		).digest()
	).decode("utf-8")

	if hs != chunk_hash:
		return 400

	path = os.path.join(config.get_config()["work_directory"], fname)
	size = 0

	with open(path, "rb+") as f:
		f.seek(offset)
		size = f.write(data)


	conn = database.get_conn()
	conn.cursor().execute(
		"UPDATE chunk SET is_downloaded = 1, size = ? WHERE hash = ?",
		[size, chunk_hash]
	)
	conn.commit()
	

	if conn.execute(
		"SELECT hash FROM chunk WHERE fid = ? AND is_downloaded = 0",
		[fid]
	).fetchone() is None:
		conn.execute(
			"UPDATE file SET is_ready = 1, date_ready = ? WHERE id = ?",
			[common.get_current_date(), fid]
		)
		conn.commit()

		try:
			thumbnailer.thumbnail(path, fid)
		except:
			pass

	return None


def reserve_file(fname, size):
	path = os.path.join(config.get_config()["work_directory"], fname)

	bt = bytes(b"\0") * size

	with open(path, "wb") as f:
		f.write(bt)

def get_thumbnail(file_id):
	path = f"{get_config()["thumbnail_path"]}/{file_id}"
	data = None
	try:
		with open(path, "rb") as f:
			data = f.read()
	except:
		pass
	return data