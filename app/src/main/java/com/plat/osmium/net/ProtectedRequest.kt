package com.plat.osmium.net

import com.android.volley.AuthFailureError
import com.android.volley.NetworkResponse
import com.android.volley.NoConnectionError
import com.android.volley.ParseError
import com.android.volley.Request
import com.android.volley.Response
import com.android.volley.toolbox.HttpHeaderParser
import java.security.MessageDigest
import kotlin.io.encoding.Base64
import kotlin.random.Random


class ProtectedRequest(
  method: Int,
  url: String,
  private val password: String,
  private val listener: Response.Listener<ByteArray>,
  errorListener: Response.ErrorListener,
  private val body: ByteArray = byteArrayOf(),
) : Request<ByteArray>(method, url, errorListener) {

  data class Signature(val nonce: String, val signature: String)

  private fun getNonce(): String = Base64.UrlSafe.apply {
    withPadding(Base64.PaddingOption.ABSENT)
  }.encode(Random.nextBytes(12))

  private fun sign(
    body: ByteArray,
    password: String,
    nonce: String = getNonce()
  ): Signature {
    val md = MessageDigest.getInstance("SHA-512")
    val digest = md.digest((password + nonce).encodeToByteArray() + body)
    val digestB64: String = Base64.UrlSafe.encode(digest)
    return Signature(nonce, digestB64)
  }

  override fun getHeaders(): MutableMap<String, String> {
    val mm = mutableMapOf<String, String>()
    val s = sign(body, password)
    mm["RandomString"] = s.nonce
    mm["MessageSignature"] = s.signature
    return mm
  }

  override fun getBody(): ByteArray = body

  override fun deliverResponse(response: ByteArray) = listener.onResponse(response)

  override fun parseNetworkResponse(response: NetworkResponse?): Response<ByteArray> {
    if (response == null) return Response.error(NoConnectionError())
    val headers = response.headers ?: return Response.error(ParseError())
    val respBody: ByteArray = response.data

    try {
      val nonce = headers["RandomString"]!!
      val signature = headers["MessageSignature"]!!
      val s = sign(respBody, password, nonce)
      if (s.signature != signature) return Response.error(AuthFailureError("Signature not valid"))

      return Response.success(
        respBody,
        HttpHeaderParser.parseCacheHeaders(response)
      )
    } catch (e: KotlinNullPointerException) {
      return Response.error(AuthFailureError("No signature headers"))
    }
  }
}