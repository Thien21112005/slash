package io.github.thien21112005.slash.game

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import io.github.thien21112005.slash.core.sprite.SheetFrame
import io.github.thien21112005.slash.core.sprite.SheetInfo
import org.json.JSONObject
import kotlin.math.floor

/**
 * A sprite sheet exported from Aseprite: `sprites/<name>.png` plus `sprites/<name>.json`
 * in the "array" format. Frame timing comes from [SheetInfo]; this class only draws.
 */
class SpriteSheet(val bitmap: Bitmap, val info: SheetInfo) {

    private val source = Rect()
    private val target = RectF()

    val frameWidth: Int get() = info.frames[0].width
    val frameHeight: Int get() = info.frames[0].height

    /**
     * Draws [frame] centered on ([cx], [cy]), snapped to whole pixels. [rotationDeg] turns
     * it around its center, [scale] grows it, [alpha] is 0..255.
     */
    fun draw(
        canvas: Canvas,
        frame: Int,
        cx: Float,
        cy: Float,
        paint: Paint,
        alpha: Int = 255,
        rotationDeg: Float = 0f,
        scale: Float = 1f,
    ) {
        val f = info.frames[frame]
        source.set(f.x, f.y, f.x + f.width, f.y + f.height)
        val w = f.width * scale
        val h = f.height * scale
        val left = floor(cx - w / 2f)
        val top = floor(cy - h / 2f)
        target.set(left, top, left + w, top + h)
        paint.alpha = alpha
        if (rotationDeg == 0f) {
            canvas.drawBitmap(bitmap, source, target, paint)
        } else {
            canvas.save()
            canvas.rotate(rotationDeg, floor(cx), floor(cy))
            canvas.drawBitmap(bitmap, source, target, paint)
            canvas.restore()
        }
        paint.alpha = 255
    }

    /** Draws the frame of [tag] that shows [elapsedMs] after the tag started. */
    fun drawTag(
        canvas: Canvas,
        tag: String,
        elapsedMs: Long,
        cx: Float,
        cy: Float,
        paint: Paint,
        loop: Boolean = true,
        alpha: Int = 255,
        rotationDeg: Float = 0f,
        scale: Float = 1f,
    ) = draw(canvas, info.frameIndex(tag, elapsedMs, loop), cx, cy, paint, alpha, rotationDeg, scale)

    companion object {
        /** Loads `sprites/<name>.png` and `sprites/<name>.json` from the app assets. */
        fun load(assets: AssetManager, name: String): SpriteSheet {
            val json = assets.open("sprites/$name.json").bufferedReader().use { it.readText() }
            val options = BitmapFactory.Options().apply { inScaled = false }
            val bitmap = assets.open("sprites/$name.png").use { BitmapFactory.decodeStream(it, null, options) }
                ?: error("Cannot decode sprites/$name.png")
            return SpriteSheet(bitmap, parse(json))
        }

        fun parse(json: String): SheetInfo {
            val root = JSONObject(json)
            val framesJson = root.getJSONArray("frames")
            val frames = (0 until framesJson.length()).map { i ->
                val entry = framesJson.getJSONObject(i)
                val rect = entry.getJSONObject("frame")
                SheetFrame(rect.getInt("x"), rect.getInt("y"), rect.getInt("w"), rect.getInt("h"), entry.getInt("duration"))
            }
            val tags = LinkedHashMap<String, IntRange>()
            val tagsJson = root.optJSONObject("meta")?.optJSONArray("frameTags")
            if (tagsJson != null) {
                for (i in 0 until tagsJson.length()) {
                    val tag = tagsJson.getJSONObject(i)
                    tags[tag.getString("name")] = tag.getInt("from")..tag.getInt("to")
                }
            }
            return SheetInfo(frames, tags)
        }
    }
}

/** Every sprite sheet the game draws, loaded once from the assets. */
class Sprites(assets: AssetManager) {
    val byteBug = SpriteSheet.load(assets, "byte-bug")
    val dataCore = SpriteSheet.load(assets, "data-core")
    val bomb = SpriteSheet.load(assets, "corrupted-bomb")
    val explosion = SpriteSheet.load(assets, "explosion")
    val slashHit = SpriteSheet.load(assets, "slash-hit")
    val spark = SpriteSheet.load(assets, "spark")
    val blade = SpriteSheet.load(assets, "blade")
    val trail = SpriteSheet.load(assets, "trail")
    val digits = PixelDigits(SpriteSheet.load(assets, "digits"), advance = 8f)
    val bigDigits = PixelDigits(SpriteSheet.load(assets, "digits-big"), advance = 15f)
    val countdown = SpriteSheet.load(assets, "countdown")
    val banners = SpriteSheet.load(assets, "banners")
    val shockwave = SpriteSheet.load(assets, "shockwave")
    val heart = SpriteSheet.load(assets, "heart")
    val icons = SpriteSheet.load(assets, "icons")
    val logo = SpriteSheet.load(assets, "logo")
    val background = SpriteSheet.load(assets, "bg-cyberspace")
}
