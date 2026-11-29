package edu.hitsz.aircraftwar2026.adapter;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import java.util.List;

import edu.hitsz.aircraftwar2026.R;
import edu.hitsz.aircraftwar2026.data.ScoreRecord;

/**
 * 排行榜适配器（BaseAdapter + ViewHolder 视图复用）。
 *
 * <p>为什么用 BaseAdapter 而不是 ArrayAdapter/SimpleAdapter：
 * 每行除了文本还有"删除"按钮，需要在 Adapter 内部直接给控件绑定点击事件，
 * 这正是 BaseAdapter 的适用场景（ArrayAdapter 无法在内部绑事件，
 * SimpleAdapter 要在 ListView 外部遍历控件，耦合度高）。</p>
 *
 * <p>视图复用：{@code convertView} 不为空时直接取已缓存的 ViewHolder，
 * 避免滚动时反复 {@code findViewById} / inflate。</p>
 */
public class RankAdapter extends BaseAdapter {

    /** 删除回调：由 Activity 决定怎么删（数据源与 UI 分离） */
    public interface OnDeleteClickListener {
        void onDelete(ScoreRecord record);
    }

    private final LayoutInflater inflater;
    private final List<ScoreRecord> records;
    private final OnDeleteClickListener deleteListener;
    /** 新写入的记录 id，用于高亮"刚打出的这一局" */
    private final long highlightId;

    public RankAdapter(Context context, List<ScoreRecord> records,
                       long highlightId, OnDeleteClickListener deleteListener) {
        this.inflater = LayoutInflater.from(context);
        this.records = records;
        this.highlightId = highlightId;
        this.deleteListener = deleteListener;
    }

    @Override
    public int getCount() {
        return records.size();
    }

    @Override
    public ScoreRecord getItem(int position) {
        return records.get(position);
    }

    @Override
    public long getItemId(int position) {
        return records.get(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_rank, parent, false);
            holder = new ViewHolder();
            holder.rank = convertView.findViewById(R.id.tv_rank);
            holder.name = convertView.findViewById(R.id.tv_name);
            holder.meta = convertView.findViewById(R.id.tv_meta);
            holder.score = convertView.findViewById(R.id.tv_score);
            holder.delete = convertView.findViewById(R.id.btn_delete);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        ScoreRecord record = records.get(position);
        holder.rank.setText(String.valueOf(position + 1));
        holder.name.setText(record.getName());
        holder.meta.setText(buildMeta(record));
        holder.score.setText(String.valueOf(record.getScore()));

        // 第一名高亮（金色），刚打出的记录用蓝色描边感更强的底色
        boolean isFirst = position == 0;
        boolean isHighlight = record.getId() == highlightId && highlightId > 0;
        if (isFirst) {
            convertView.setBackgroundColor(0x33FFD54F);
            holder.rank.setTextColor(0xFFFFD54F);
            holder.score.setTextColor(0xFFFFD54F);
            holder.name.setTextColor(0xFFFFF8E1);
        } else {
            convertView.setBackgroundColor(isHighlight ? 0x334FC3F7 : Color.TRANSPARENT);
            holder.rank.setTextColor(0xFF4FC3F7);
            holder.score.setTextColor(0xFFEAF6FF);
            holder.name.setTextColor(0xFFEAF6FF);
        }

        // 行内删除按钮：position 会被复用，所以按 record 删除而不是按位置
        holder.delete.setFocusable(false);
        holder.delete.setOnClickListener(v -> {
            if (deleteListener != null) {
                deleteListener.onDelete(record);
            }
        });
        return convertView;
    }

    private String buildMeta(ScoreRecord record) {
        String difficulty = record.getDifficulty() == null ? "-" : record.getDifficulty();
        String time = record.getTime() == null ? "" : record.getTime();
        return difficulty + " · " + time;
    }

    /** ViewHolder：缓存行内控件，避免重复 findViewById */
    private static final class ViewHolder {
        private TextView rank;
        private TextView name;
        private TextView meta;
        private TextView score;
        private Button delete;
    }
}
