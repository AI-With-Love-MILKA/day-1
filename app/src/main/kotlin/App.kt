import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.json.*

suspend fun main() {

    val apiKey = System.getenv("OPENAI_API_KEY")
        ?: error("Set OPENAI_API_KEY environment variable")

    val client = HttpClient(CIO)

    println("Введите prompt (или 'exit'):")

    while (true) {

        print("> ")
        val prompt = readln()

        if (prompt.lowercase() == "exit") break

        val requestJson = buildJsonObject {
            put("model", "gpt-5.1-codex-mini")
            put("input", prompt)
        }

        val responseText = client.post("https://api.openai.com/v1/responses") {
            header(HttpHeaders.Authorization, "Bearer $apiKey")
            contentType(ContentType.Application.Json)
            setBody(requestJson.toString())
        }.bodyAsText()

        val json = Json.parseToJsonElement(responseText).jsonObject

        val answer = buildString {
            val output = json["output"]?.jsonArray ?: return@buildString
            for (item in output) {
                val obj = item.jsonObject
                if (obj["type"]?.jsonPrimitive?.content != "message") continue
                val contentArr = obj["content"]?.jsonArray ?: continue
                for (c in contentArr) {
                    val cObj = c.jsonObject
                    if (cObj["type"]?.jsonPrimitive?.content == "output_text") {
                        append(cObj["text"]?.jsonPrimitive?.content ?: "")
                    }
                }
            }
        }.ifBlank { "Ошибка: не нашёл output_text внутри output[]" }

        println("\nLLM:\n$answer\n")
        println()
    }

    client.close()
}
