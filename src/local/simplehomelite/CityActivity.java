package local.simplehomelite;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import org.json.JSONArray;
import org.json.JSONObject;

/** Remote-first browser. The only online action before a selection is an explicit search. */
public final class CityActivity extends Activity {
    private static final int SEARCH = -3, CLEAR = -4, SAVE = -5, BACK = -6;
    private final ArrayList<Page> history = new ArrayList<Page>();
    private int serial;
    private float scale;
    private LinearLayout body;
    private TextView heading, detail, hint;
    private ListView list;

    private static final class Page {
        final String title, description;
        final ArrayList<PlaceCatalog> items = new ArrayList<PlaceCatalog>();
        int position;
        Page(String title, String description) { this.title = title; this.description = description; }
        void add(int action, String text) { items.add(new PlaceCatalog(action, text, null)); }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        scale = getResources().getDisplayMetrics().heightPixels / 720f;
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xff0c2333);
        root.setPadding(px(82), px(32), px(82), px(22));
        heading = text(35, 0xfffcf3dc);
        detail = text(21, 0xffb6d4d9);
        hint = text(19, 0xffb6d4d9);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        root.addView(heading, -1, px(59));
        root.addView(detail, -1, px(74));
        root.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        root.addView(hint, -1, px(50));
        setContentView(root);
        Place current = WeatherFeed.selected(this);
        Page first = new Page("天气城市", current == null
                ? "未设置城市，当前离线。可以直接返回，稍后再选。"
                : "当前地点    " + current.label + "    ·    " + current.zone);
        first.add(0, "国内省市区县");
        first.add(1, "全球主要城市");
        first.add(SEARCH, "联网搜索地名");
        if (current != null) first.add(CLEAR, "清除天气地点");
        push(first);
    }

    private int px(int n) { return Math.round(n * scale); }

    private TextView text(int size, int color) {
        TextView v = new TextView(this);
        v.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(size));
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setEllipsize(TextUtils.TruncateAt.END);
        v.setMaxLines(2);
        return v;
    }

    private void push(Page page) {
        history.add(page);
        render(page);
    }

    private void render(final Page page) {
        serial++;
        body.removeAllViews();
        heading.setText(page.title);
        detail.setText(page.description);
        hint.setText("↑ ↓ 选择      ← → 翻页      确定进入      返回上一级      ·      地名来自 GeoNames");
        if (page.items.isEmpty()) {
            searchForm();
            return;
        }
        list = new ListView(this);
        list.setSelector(new ColorDrawable(0x00000000));
        list.setDivider(new ColorDrawable(0xff0c2333));
        list.setDividerHeight(px(6));
        list.setAdapter(new BaseAdapter() {
            public int getCount() { return page.items.size(); }
            public Object getItem(int i) { return page.items.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i, View convert, ViewGroup parent) {
                TextView row = (TextView) convert;
                if (row == null) {
                    row = text(26, 0xfff7f2e5);
                    row.setPadding(px(23), 0, px(19), 0);
                    row.setHeight(px(64));
                    row.setTextColor(new android.content.res.ColorStateList(
                        new int[][]{new int[]{android.R.attr.state_selected},new int[]{android.R.attr.state_pressed},new int[]{}},
                        new int[]{0xff0a2130,0xff0a2130,0xfffcf3dc}));
                    StateListDrawable state = new StateListDrawable();
                    state.addState(new int[]{android.R.attr.state_selected}, new ColorDrawable(0xffffebc6));
                    state.addState(new int[]{android.R.attr.state_pressed}, new ColorDrawable(0xffffebc6));
                    state.addState(new int[]{}, new ColorDrawable(0xff163548));
                    row.setBackground(state);
                }
                PlaceCatalog item = page.items.get(i);
                row.setText(item.title + (item.page >= 0 ? "    ›" : ""));
                return row;
            }
        });
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> parent, View view, int index, long id) {
                page.position = index;
                choose(page.items.get(index));
            }
        });
        body.addView(list, -1, -1);
        list.requestFocus();
        list.setSelection(page.position);
        if (page.items.get(0).page == SAVE)
            hint.setText("按确定保存      返回撤销本次选择      ·      主时钟不变");
    }

    private void choose(PlaceCatalog choice) {
        switch (choice.page) {
            case BACK: onBackPressed(); return;
            case SAVE:
                WeatherFeed.choose(this, choice.place);
                setResult(RESULT_OK);
                finish();
                return;
            case CLEAR:
                confirm(null);
                return;
            case SEARCH:
                push(new Page("联网搜索地名", "只有按下「提交搜索」才会向 Open-Meteo 发送搜索词。"
                        + "请仅输入地名，不要输入住址。"));
                return;
            case -1: confirm(choice.place); return;
            case -2: return;
            default: load(choice, null);
        }
    }

    private void confirm(Place point) {
        int mode = BridgeService.prefs(this).getInt("scene_source", 0);
        String explanation = mode == 0 ? "天气和西湖光影将跟随此地。"
                : mode == 1 ? "天气跟随此地，西湖光影跟随杭州。" : "天气跟随此地，西湖保留经典景色。";
        Page page = point == null
                ? new Page("清除天气地点", "将清除当前地点和天气缓存，恢复离线赏景。")
                : new Page(point.label, point.zone + "    ·    " + explanation
                        + "\n确认后向 Open-Meteo 发送地点坐标和时区，只保存一个天气地点。");
        page.items.add(new PlaceCatalog(SAVE, point == null ? "确定清除" : "确定使用此地", point));
        page.add(BACK, "取消");
        push(page);
    }

    private void searchForm() {
        list = null;
        hint.setText("输入地名后按 ↓ 选择提交      返回取消      ·      不保存搜索记录");
        final EditText input = new EditText(this);
        input.setHint("输入至少两个字符，如 东京 或 Tokyo");
        input.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(27));
        input.setSingleLine();
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(72)});
        input.setImeOptions(EditorInfo.IME_ACTION_NEXT | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        input.setSaveEnabled(false);
        final Button submit = new Button(this);
        submit.setText("提交搜索");
        submit.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(25));
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView view, int action, KeyEvent event) {
                ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                        .hideSoftInputFromWindow(input.getWindowToken(), 0);
                submit.requestFocus();
                return true;
            }
        });
        submit.setOnClickListener(new View.OnClickListener() {
            public void onClick(View view) {
                String term = input.getText().toString().trim();
                if (term.length() < 2) {
                    hint.setText("请输入至少两个字符");
                    input.requestFocus();
                    return;
                }
                if (WeatherFeed.paused() > 0) { hint.setText("服务限流，请稍后再试"); return; }
                ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                        .hideSoftInputFromWindow(input.getWindowToken(), 0);
                load(null, term);
            }
        });
        body.addView(input, -1, px(83));
        body.addView(submit, px(245), px(74));
        input.requestFocus();
    }

    private void load(final PlaceCatalog link, final String term) {
        final int ticket = ++serial;
        list = null;
        final Page target = term == null ? new Page(link.title, "离线浏览    ·    选择地点后可预览，确认后生效")
                : new Page("搜索结果", "地名来自 Open-Meteo / GeoNames    ·    请核对同名地点");
        body.removeAllViews();
        hint.setText(term == null ? "正在读取离线地名…" : "正在联网搜索…");
        new Thread("JianPingPlaces") {
            public void run() {
                try {
                    if (term != null) {
                        search(term, target);
                    } else {
                        InputStream data = getAssets().open("places.dat");
                        try { target.items.addAll(PlaceCatalog.read(data, link.page)); }
                        finally { data.close(); }
                    }
                    if (target.items.isEmpty()) target.add(BACK, "未找到可用地点，返回重新选择");
                } catch (WeatherHttps.Limited limited) {
                    WeatherFeed.limited();
                    target.add(BACK, "服务限流，返回离线选择");
                } catch (Exception error) {
                    target.add(BACK, term == null ? "地名读取失败，返回" : "搜索失败，请检查网络或返回离线选择");
                }
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (ticket == serial && !isFinishing()) push(target);
                    }
                });
            }
        }.start();
    }

    private static void search(String term, Page page) throws Exception {
        JSONArray values = new JSONObject(WeatherHttps.search(term)).optJSONArray("results");
        if (values == null) return;
        for (int i = 0; i < values.length() && i < 15; i++) {
            JSONObject row = values.optJSONObject(i);
            if (row == null) continue;
            LinkedHashSet<String> names = new LinkedHashSet<String>();
            for (String key : new String[]{"country","admin1","admin2","admin3","admin4","name"})
                if (!row.isNull(key) && !row.optString(key).isEmpty()) names.add(row.optString(key));
            try {
                Place point = new Place(row.optString("id"), row.optString("name"),
                        "CN".equals(row.optString("country_code")) ? "Asia/Shanghai" : row.optString("timezone"),
                        row.optDouble("latitude"), row.optDouble("longitude"), TextUtils.join(" · ", names));
                page.items.add(new PlaceCatalog(-1, point.label, point));
            } catch (IllegalArgumentException invalid) { /* Skip incomplete results or unknown time zones. */ }
        }
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        int key = event.getKeyCode();
        if (list != null && list.hasFocus() && list.getCount() > list.getChildCount()
                && (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT)) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                int step = Math.max(1, list.getChildCount() - 1);
                int next = list.getSelectedItemPosition() + (key == KeyEvent.KEYCODE_DPAD_RIGHT ? step : -step);
                list.setSelection(Math.max(0, Math.min(list.getCount() - 1, next)));
            }
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override public void onBackPressed() {
        if (body.getChildCount() == 0) {
            render(history.get(history.size() - 1));
        } else if (history.size() <= 1) {
            finish();
        } else {
            history.remove(history.size() - 1);
            render(history.get(history.size() - 1));
        }
    }

    @Override protected void onDestroy() {
        serial++;
        super.onDestroy();
    }
}
