package com.ccnc.favmenu;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * ☆(별) 버튼으로 열리는 즐겨찾기 메뉴. 앱 타일을 탭하면 실행하고 닫힘.
 * HMG-API star_key 가 이 액티비티를 열고, 순정 전체 메뉴에도 '즐겨찾기 메뉴'로 등록됨.
 */
public final class SettingsActivity extends Activity {
    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(16), dp(20), dp(16));

        TextView title = new TextView(this);
        title.setText("즐겨찾기 메뉴");
        title.setTextSize(20f);
        title.setPadding(0, 0, 0, dp(12));
        root.addView(title);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(4);
        for (final Targets.T t : Targets.LIST) {
            Button b = new Button(this);
            b.setText(t.label);
            b.setAllCaps(false);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { Launcher.launch(SettingsActivity.this, t); finish(); }
            });
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = dp(150); lp.height = dp(110);
            lp.setMargins(dp(6), dp(6), dp(6), dp(6));
            grid.addView(b, lp);
        }
        root.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        setContentView(root);
        setFinishOnTouchOutside(true);
    }
    private int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density+0.5f); }
}
