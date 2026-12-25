package com.kdt.mcgui;

import android.content.*;
import android.util.*;
import android.graphics.*;
import android.widget.EditText;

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
		setBackgroundResource(git.artdeell.mojo.R.drawable.bg_input);
		setTextColor(Color.WHITE);
		setHintTextColor(Color.parseColor("#8A80B8"));
		int pad = (int) (12 * getResources().getDisplayMetrics().density);
		setPadding(pad, pad, pad, pad);
	}
}
