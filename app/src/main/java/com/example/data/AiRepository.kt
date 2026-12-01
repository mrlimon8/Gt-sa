package com.example.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

interface AiRepository {
    val isUsingPlaceholder: Boolean
    fun generateAssistantResponseStream(prompt: String): Flow<String>
}

class PlaceholderAiRepository : AiRepository {
    override val isUsingPlaceholder: Boolean = true

    override fun generateAssistantResponseStream(prompt: String): Flow<String> = flow {
        val sampleResponse = buildSampleResponse(prompt)
        val words = sampleResponse.split(" ")
        val builder = StringBuilder()
        for (index in words.indices) {
            if (index > 0) builder.append(" ")
            builder.append(words[index])
            emit(builder.toString())
            delay(20L)
        }
    }

    private fun buildSampleResponse(prompt: String): String {
        val lower = prompt.lowercase()
        val body = when {
            "cleo" in lower || "mod" in lower || "script" in lower -> {
                "1. Enable 'CLEO 4 Android Runtime' in the Mod Hub tab.\n" +
                    "2. Place your .cs script files inside your linked PC GTA:SA directory under /cleo/.\n" +
                    "3. Keep .fxt text files in /cleo/cleo_text/ if a mod includes custom menu labels.\n" +
                    "4. Launch the game and swipe down from the top-center of the screen to open the CLEO menu."
            }
            "cheat" in lower || "health" in lower || "weapon" in lower -> {
                "Popular PC-compatible cheat codes (type via Bluetooth keyboard or CLEO cheat menu):\n" +
                    "• HESOYAM — Full Health, Armor & $250,000\n" +
                    "• KJKSZPJ — Weapon Set 2 (Professional)\n" +
                    "• AEZAKMI — Never Wanted\n" +
                    "• ROCKETMAN — Spawn Jetpack\n" +
                    "• JUMPJET — Spawn Hydra Jet"
            }
            "fps" in lower || "graphic" in lower || "lag" in lower || "optimiz" in lower -> {
                "Recommended settings in the Graphics tab for smooth 60 FPS:\n" +
                    "• Resolution Scale: 100% (or 75% on mid-range GPUs)\n" +
                    "• FPS Cap Target: 60 FPS\n" +
                    "• Shadows Quality: Medium (High/Ultra only on flagship SoCs)\n" +
                    "• Anti-Aliasing: MSAA 2x or None\n" +
                    "• Draw Distance: 1.0x for balanced thermal performance."
            }
            "track" in lower || "mission" in lower || "smoke" in lower -> {
                "Tip for 'Wrong Side of the Tracks':\n" +
                    "Keep the Sanchez slightly to the right of the train tracks rather than right next to the train cars. That gives Big Smoke a clear line of sight above the carriage roof so he eliminates all four Vagos before reaching the tunnel."
            }
            else -> {
                "For best results with GT SA:\n" +
                    "• Link your original PC GTA: San Andreas folder on the Launcher tab.\n" +
                    "• Toggle installed CLEO, texture, and shader packs in Mod Hub.\n" +
                    "• Back up your GTASAsf*.b save files regularly in the Saves tab."
            }
        }
        return "[Sample Response — Firebase Setup Declined]\n\n$body"
    }
}
