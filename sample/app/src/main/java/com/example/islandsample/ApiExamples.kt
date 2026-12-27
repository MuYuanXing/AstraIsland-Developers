package com.example.islandsample

import android.graphics.Bitmap
import com.astraisland.sdk.BarIconButton
import com.astraisland.sdk.BuiltinSymbol
import com.astraisland.sdk.ButtonStyle
import com.astraisland.sdk.Capsule
import com.astraisland.sdk.CapsuleTrailing
import com.astraisland.sdk.EmphasisCard
import com.astraisland.sdk.IslandActivity
import com.astraisland.sdk.IslandClient
import com.astraisland.sdk.IslandImage
import com.astraisland.sdk.IslandResult
import com.astraisland.sdk.LockScreenVisibility
import com.astraisland.sdk.MessageCard
import com.astraisland.sdk.ProgressCard
import com.astraisland.sdk.StatusCard
import com.astraisland.sdk.TextButton

/** 接口说明中的常用示例。请在后台线程调用。 */
object ApiExamples {
    fun publishSong(session: android.media.session.MediaSession, current: android.media.MediaMetadata) {
        val song = com.astraisland.sdk.IslandSong.Builder("studio-001", "沿河散步")
            .setArtist("示例乐队")
            .setAlbum("星期六")
            .setDurationMs(183000)
            .setLyrics("[00:03.500]河岸亮起第一盏灯\n[00:08.000]脚步跟着晚风")
            .build()
        session.setMetadata(song.applyTo(current))
    }

    /** 示例一：下载进度（4dp 锥形光进度条 + 纯白大百分比）。 */
    fun showDownload(client: IslandClient, percent: Int): IslandResult {
        val fraction = percent / 100f
        val capsule = Capsule.Builder(IslandImage.symbol(BuiltinSymbol.DOWNLOAD))
            .setTrailing(CapsuleTrailing.progress(fraction))
            .build()
        val card = ProgressCard.Builder("正在下载离线地图")
            .setSubtitle("剩余约 2 分钟")
            .setImage(IslandImage.symbol(BuiltinSymbol.DOWNLOAD))
            .setProgress(fraction)
            .addButton(TextButton("pause_download", "暂停"))
            .addButton(TextButton("cancel_download", "取消", ButtonStyle.DESTRUCTIVE))
            .build()
        val activity = IslandActivity.Builder("download-map", capsule, card)
            .setAccentColor(0xFF0A84FF.toInt())
            .build()
        return client.start(activity)
    }

    /** 示例二：可回复的消息（单行紧凑回复栏 + 内嵌语音图标 + 右侧文字胶囊）。 */
    fun showMessage(client: IslandClient, avatar: Bitmap, notificationId: Int): IslandResult {
        val capsule = Capsule.Builder(IslandImage.picture(avatar))
            .setLabel("小明")
            .setTrailing(CapsuleTrailing.text("晚上一起吃饭吗？"))
            .build()
        val card = MessageCard.Builder("小明", "晚上一起吃饭吗？")
            .setAvatar(IslandImage.picture(avatar))
            .setReplyEnabled(true)
            .addButton(TextButton("mark_read", "标为已读"))
            .addButton(BarIconButton("voice", IslandImage.symbol(BuiltinSymbol.MESSAGE), "语音回复"))
            .build()
        val activity = IslandActivity.Builder("chat-xiaoming", capsule, card)
            .setPostedAt(System.currentTimeMillis())
            .setOwnNotification(notificationId)
            .setLockScreenVisibility(LockScreenVisibility.TITLE_ONLY)
            .build()
        return client.start(activity)
    }

    /** 示例三：强调卡片中的取件码（无框 30sp 焦点码 + 右侧柔白复制胶囊）。 */
    fun showPickupCode(client: IslandClient, code: String): IslandResult {
        val capsule = Capsule.Builder(IslandImage.symbol(BuiltinSymbol.DOWNLOAD))
            .setTrailing(CapsuleTrailing.number(code))
            .build()
        val card = EmphasisCard.Builder("取件码", code)
            .setSubtitle("菜鸟驿站 · 西溪东门 2 号柜")
            .setBody("营业至 21:00，凭取件码或扫码开柜")
            .setImage(IslandImage.symbol(BuiltinSymbol.DOWNLOAD))
            .addButton(TextButton("copy_code", "复制取件码", ButtonStyle.PRIMARY))
            .build()
        val activity = IslandActivity.Builder("pickup-code", capsule, card)
            .setPostedAt(System.currentTimeMillis())
            .setAlertOnStart(true)
            .build()
        return client.start(activity)
    }

    /** 示例四：液态波浪充能状态卡片（整卡动态双层液态波浪 + 32sp 纯白百分比 + 停止圆钮）。 */
    fun showPowerBank(client: IslandClient, percent: Int): IslandResult {
        val safePercent = percent.coerceIn(0, 100)
        val capsule = Capsule.Builder(IslandImage.symbol(BuiltinSymbol.BATTERY))
            .setLabel("无线快充")
            .setTrailing(CapsuleTrailing.number("$safePercent%"))
            .build()
        val card = StatusCard.Builder("磁吸移动电源 Pro")
            .setSubtitle("无线快充中 · 15W")
            .setImage(IslandImage.symbol(BuiltinSymbol.BATTERY))
            .setLevelPercent(safePercent)
            .setStopButton(true)
            .build()
        val activity = IslandActivity.Builder("powerbank", capsule, card)
            .setAccentColor(0xFF0A84FF.toInt())
            .build()
        return client.start(activity)
    }
}
