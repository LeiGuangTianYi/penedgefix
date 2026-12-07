package com.oplus.penedgefix;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.TextView;

public class MainActivity extends Activity {
    @Override
        protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView view = new TextView(this);
        view.setText("PenEdgeFix 已安装。\n\n"
                + "在 LSPosed 中启用本模块，作用域勾选“系统界面 / com.android.systemui”，"
                + "然后重启平板或软重启 SystemUI。\n\n"
                + "作用：手写笔侧边返回时临时绕过 IPE 防误触；手指的防误触不变。");
        view.setTextSize(16f);
        view.setTextColor(Color.BLACK);
        view.setGravity(Gravity.CENTER);
        view.setPadding(48, 48, 48, 48);
        setContentView(view);
    }
}
