package com.kdt.mcgui;

import android.content.*;
import android.util.*;
import android.graphics.*;
import android.widget.EditText;
import net.kdt.pojavlaunch.R;

public class MineEditText extends androidx.appcompat.widget.AppCompatEditText {
	public MineEditText(Context ctx) {
		super(ctx);
		init();
	}

	public MineEditText(Context ctx, AttributeSet attrs) {
		super(ctx, attrs);
		init();
	}

	public void init() {
		setBackgroundResource(R.drawable.bg_input);
		setTextColor(0xFFFFFFFF);
		setHintTextColor(0xFF8B87A8);
		int pd = (int) (12 * getResources().getDisplayMetrics().density);
		setPadding(pd, pd / 2, pd, pd / 2);
	}
}
