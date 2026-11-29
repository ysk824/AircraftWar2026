package edu.hitsz.aircraftwar2026;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

import edu.hitsz.aircraftwar2026.adapter.RankAdapter;
import edu.hitsz.aircraftwar2026.data.Prefs;
import edu.hitsz.aircraftwar2026.data.ScoreManager;
import edu.hitsz.aircraftwar2026.data.ScoreRecord;

/**
 * 排行榜页面（实验四：列表页 + BaseAdapter + 本地存储）。
 *
 * <p>页面只做三件事：把数据交给 Adapter 展示、响应"删除/添加"、切换存储实现。
 * 数据的读写全部委托给 {@link ScoreManager}（内部是 {@code ScoreDao}），
 * 这就是"数据视图分离"：以后换成 SQLite、换成网络排行榜，本类都不用改。</p>
 */
public class RankActivity extends Activity implements View.OnClickListener {

    private static final String TAG = "RankActivity";
    /** 从游戏结束页跳过来时携带的记录 id，用于高亮刚打完的这一局 */
    public static final String EXTRA_HIGHLIGHT_ID = "extra_highlight_id";

    private ScoreManager scoreManager;
    private Prefs prefs;

    private ListView rankListView;
    private TextView emptyView;
    private TextView storageInfo;
    private RankAdapter adapter;

    private long highlightId = -1;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_rank);

        scoreManager = new ScoreManager(this);
        prefs = new Prefs(this);
        highlightId = getIntent().getLongExtra(EXTRA_HIGHLIGHT_ID, -1);

        rankListView = findViewById(R.id.lv_rank);
        emptyView = findViewById(R.id.tv_empty);
        storageInfo = findViewById(R.id.tv_storage_info);
        findViewById(R.id.btn_add).setOnClickListener(this);
        findViewById(R.id.btn_storage).setOnClickListener(this);
        // 首次加载放在 onResume 里，避免 onCreate 与 onResume 各查一次数据库
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 从其它页面返回时重新读一次，保证列表与存储一致
        refreshRanking();
    }

    /**
     * 读取数据 → 重建 Adapter → 刷新列表与统计信息。
     */
    private void refreshRanking() {
        List<ScoreRecord> records = scoreManager.getRanking();
        adapter = new RankAdapter(this, records, highlightId, this::deleteRecord);
        rankListView.setAdapter(adapter);

        boolean empty = records.isEmpty();
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);

        String info = getString(R.string.rank_storage_info,
                scoreManager.getStorageLabel(), records.size());
        storageInfo.setText(info);
        findViewById(R.id.btn_storage).setContentDescription(
                getString(R.string.rank_storage_switch) + " " + scoreManager.getStorageLabel());
        Log.d(TAG, "刷新排行榜：" + records.size() + " 条，存储=" + scoreManager.getStorageLabel());
    }

    /**
     * 删除一条记录（由 Adapter 的行内按钮回调）：先改数据源，再刷新列表。
     */
    private void deleteRecord(ScoreRecord record) {
        int count = scoreManager.deleteScore(record.getId());
        Log.d(TAG, "删除记录 " + record.getId() + "，影响 " + count + " 行");
        if (count > 0) {
            Toast.makeText(this, R.string.rank_deleted, Toast.LENGTH_SHORT).show();
            refreshRanking();
        }
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        if (id == R.id.btn_add) {
            showAddDialog();
        } else if (id == R.id.btn_storage) {
            String label = scoreManager.switchStorage();
            Toast.makeText(this, getString(R.string.rank_storage_changed, label),
                    Toast.LENGTH_SHORT).show();
            refreshRanking();
        }
    }

    /**
     * 手动添加一条记录（对应课程示例里的"＋ 添加记录"）。
     */
    private void showAddDialog() {
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_add_score, null, false);
        EditText nameInput = content.findViewById(R.id.et_name);
        EditText scoreInput = content.findViewById(R.id.et_score);
        nameInput.setText(prefs.getPlayerName());

        new AlertDialog.Builder(this)
                .setTitle(R.string.rank_add)
                .setView(content)
                .setPositiveButton(R.string.confirm, (dialog, which) -> {
                    String name = nameInput.getText().toString().trim();
                    if (name.isEmpty()) {
                        name = getString(R.string.anonymous);
                    }
                    int score = parseScore(scoreInput.getText().toString());
                    prefs.setPlayerName(name);
                    long newId = scoreManager.addScore(name, score, prefs.getDifficulty());
                    highlightId = newId;
                    refreshRanking();
                    Toast.makeText(this, getString(R.string.rank_added, score), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private int parseScore(String text) {
        try {
            int value = Integer.parseInt(text.trim());
            // 分数做范围校验，避免手动输入 99999999 把榜单刷爆
            return Math.max(0, Math.min(value, 100000));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * 供其它页面跳转使用的小工具（GameActivity 保存成绩后跳过来）。
     */
    public static Intent newIntent(android.content.Context context, long highlightId) {
        Intent intent = new Intent(context, RankActivity.class);
        intent.putExtra(EXTRA_HIGHLIGHT_ID, highlightId);
        return intent;
    }
}
