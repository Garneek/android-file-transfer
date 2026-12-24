import json
import sqlite3

from server import common, files
import server.database as db

def file_to_dict(file, chunks):
	return {
			"id": file[4],
			"name": file[0],
			"size": file[1],
			"chunk-n": file[2],
			"chunk-size": file[3],
			"chunks": [
				{
					"id": x[0],
					"offset": x[1]
				} for x in chunks
			],
		}



def get_file_data(dt: None|str):
	conn = db.get_conn()
	query = """SELECT 
			name, size, chunk_n, chunk_size, id
			FROM file WHERE is_ready = 1 AND date_ready > ?"""

	data = conn.cursor().execute(
		query, 
		[dt if dt is not None else "0000.00.00 00:00"]
	).fetchall()

	for i in range(len(data)):
		x = data[i]
		fid = x[4]
	
		chunks = conn.cursor().execute(
			"""SELECT hash, offset FROM chunk
				WHERE fid = ?
			""",
			[fid]
		).fetchall()

		data[i] = file_to_dict(x, chunks)
	return data

def get_file_data_id(fid):
	conn = db.get_conn()
	data = conn.cursor().execute(
		"""SELECT 
			name, size, chunk_n, chunk_size, id
			FROM file WHERE is_ready = 1 AND id = ?""", 
		[fid]
	).fetchone()

	if data is None:
		return None

	chunks = conn.cursor().execute(
		"""SELECT hash, offset FROM chunk
			WHERE fid = ?
		""",
		[fid]
	).fetchall()

	return file_to_dict(data, chunks)


def get_chunk_data(chunk_hash, downloaded = True) -> None|tuple[str, int, int, str]:
	try:
		d = db.get_conn().cursor().execute(
			"""SELECT file.name, chunk.offset, chunk.size, file.id FROM 
				file INNER JOIN chunk ON file.id = chunk.fid
				WHERE chunk.hash = ? AND chunk.is_downloaded = ?
				""",
			[chunk_hash, int(downloaded)]
		).fetchone()

		return d
	except:
		return None


def add_file_data(data) -> int|None:
	try:
		json_data = json.loads(data)
		fid = json_data["id"]
		
		conn = db.get_conn()

		if (conn.cursor().execute("SELECT id FROM file WHERE id = ?", [fid]).fetchone() is not None):
			return 409

		name = json_data["name"]	
		size = json_data["size"]	
		chunk_n = json_data["chunk-n"]
		chunk_size = json_data["chunk-size"]
		chunks = json_data["chunks"]


		conn.cursor().execute(
			"""INSERT INTO file 
				(id, name, size, chunk_n, chunk_size, is_ready, date_ready) 
				VALUES
				(?, ?, ?, ?, ?, ?, ?)""",
			[fid, name, size, chunk_n, chunk_size, 0, common.get_not_ready_date()]
		)	

		for chunk in chunks:
			db.get_conn().cursor().execute(
				"""INSERT INTO chunk 
					(hash, fid, size, offset, is_downloaded) 
					VALUES
					(?, ?, 0, ?, 0)
					""",
				[chunk["id"], fid, chunk["offset"]]
			)

		conn.commit()

		files.reserve_file(name, size)

		return None
	
	except Exception as e:
		return 400