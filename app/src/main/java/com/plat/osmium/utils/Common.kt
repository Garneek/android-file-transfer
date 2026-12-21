package com.plat.osmium.utils

import android.os.Environment
import java.io.File

fun defaultDir(): File = File(Environment.getExternalStorageDirectory().absolutePath)