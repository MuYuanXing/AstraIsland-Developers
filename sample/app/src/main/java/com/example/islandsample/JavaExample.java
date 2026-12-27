package com.example.islandsample;

import android.content.Context;

import com.astraisland.sdk.BuiltinSymbol;
import com.astraisland.sdk.ButtonStyle;
import com.astraisland.sdk.Capsule;
import com.astraisland.sdk.CapsuleTrailing;
import com.astraisland.sdk.CardTag;
import com.astraisland.sdk.CardValue;
import com.astraisland.sdk.EmphasisCard;
import com.astraisland.sdk.EndReason;
import com.astraisland.sdk.GenericCard;
import com.astraisland.sdk.IslandActivity;
import com.astraisland.sdk.IslandCallback;
import com.astraisland.sdk.IslandClient;
import com.astraisland.sdk.IslandImage;
import com.astraisland.sdk.IslandResult;
import com.astraisland.sdk.Outro;
import com.astraisland.sdk.StatusCard;
import com.astraisland.sdk.TextButton;
import com.astraisland.sdk.ToggleButton;

/** Java 调用示例。start 与 end 请在后台线程调用。 */
public final class JavaExample {
    private JavaExample() {}

    public static IslandClient connect(Context context) {
        IslandClient client = new IslandClient(context);
        client.setCallback(new IslandCallback() {
            @Override
            public void onAction(String activityId, String actionId) {
                // 处理按钮
            }

            @Override
            public void onEnded(String activityId, EndReason reason) {
                // 内容被结束
            }
        });
        client.connect();
        return client;
    }

    public static IslandResult showParking(IslandClient client) {
        Capsule capsule = new Capsule.Builder(IslandImage.appIcon())
                .setTrailing(CapsuleTrailing.text("¥12"))
                .build();
        GenericCard card = new GenericCard.Builder("停车计费")
                .setSubtitle("B2 层 052 号")
                .setTag(new CardTag("计时中"))
                .setValue(CardValue.text("¥12"))
                .setImage(IslandImage.symbol(BuiltinSymbol.INFO))
                .addButton(new TextButton("pay", "缴费", ButtonStyle.PRIMARY))
                .addButton(new TextButton("later", "稍后"))
                .addButton(new ToggleButton("remind", "提醒", true))
                .build();
        IslandActivity activity = new IslandActivity.Builder("parking", capsule, card)
                .setPostedAt(System.currentTimeMillis())
                .build();
        return client.start(activity);
    }

    public static IslandResult showPowerBank(IslandClient client, int percent) {
        Capsule capsule = new Capsule.Builder(IslandImage.symbol(BuiltinSymbol.BATTERY))
                .setTrailing(CapsuleTrailing.number(percent + "%"))
                .build();
        StatusCard card = new StatusCard.Builder("磁吸移动电源 Pro")
                .setSubtitle("无线快充中 · 15W")
                .setImage(IslandImage.symbol(BuiltinSymbol.BATTERY))
                .setLevelPercent(percent)
                .setStopButton(true)
                .build();
        IslandActivity activity = new IslandActivity.Builder("powerbank", capsule, card)
                .setAccentColor(0xFF0A84FF)
                .build();
        return client.start(activity);
    }

    public static IslandResult showPickupCode(IslandClient client, String code) {
        Capsule capsule = new Capsule.Builder(IslandImage.symbol(BuiltinSymbol.DOWNLOAD))
                .setTrailing(CapsuleTrailing.number(code))
                .build();
        EmphasisCard card = new EmphasisCard.Builder("取件码", code)
                .setSubtitle("菜鸟驿站 · 西溪东门 2 号柜")
                .addButton(new TextButton("copy", "复制取件码", ButtonStyle.PRIMARY))
                .build();
        IslandActivity activity = new IslandActivity.Builder("pickup", capsule, card)
                .setPostedAt(System.currentTimeMillis())
                .build();
        return client.start(activity);
    }

    public static IslandResult endParking(IslandClient client) {
        return client.end("parking", new Outro(true, "已缴费"));
    }
}
