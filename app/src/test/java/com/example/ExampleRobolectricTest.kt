package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.hardware.ZelloWorkClient
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `zello work json command builders emit expected payloads`() {
    val logonPass = ZelloWorkClient.buildLogonJson(
      seq = 1,
      username = "operador",
      passwordOrToken = "secreto",
      channel = "Despacho",
      useAuthToken = false,
    )
    assertTrue(logonPass.contains("\"command\":\"logon\""))
    assertTrue(logonPass.contains("\"username\":\"operador\""))
    assertTrue(logonPass.contains("\"password\":\"secreto\""))
    assertTrue(logonPass.contains("\"channels\":[\"Despacho\"]"))

    val logonToken = ZelloWorkClient.buildLogonJson(
      seq = 1,
      username = "ignored",
      passwordOrToken = "jwt.abc.def",
      channel = "Despacho",
      useAuthToken = true,
    )
    assertTrue(logonToken.contains("\"auth_token\":\"jwt.abc.def\""))
    assertFalse(logonToken.contains("\"username\""))

    val msg = ZelloWorkClient.buildSendTextJson(
      seq = 7,
      channel = "Despacho",
      text = "10-4 en ruta",
    )
    assertTrue(msg.contains("\"command\":\"send_text_message\""))
    assertTrue(msg.contains("\"seq\":7"))
    assertTrue(msg.contains("\"text\":\"10-4 en ruta\""))
  }
}
