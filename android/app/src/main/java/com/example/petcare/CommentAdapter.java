package com.example.petcare;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.petcare.model.Comment;

import java.util.List;

public class CommentAdapter extends ArrayAdapter<Comment> {

    public CommentAdapter(Context context, List<Comment> comments) {
        super(context, 0, comments);
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.comment_unit_component, parent, false);
        }
        Comment comment = getItem(position);

        TextView author = convertView.findViewById(R.id.commentAuthor);
        TextView text = convertView.findViewById(R.id.commentText);
        TextView time = convertView.findViewById(R.id.commentTime);

        author.setText(comment.getAuthorName());
        text.setText(comment.getText());
        String created = comment.getDateCreated().replace("T", " ");
        time.setText(comment.isEdited() ? created + " " + getContext().getString(R.string.edited) : created);

        // atitraukimas pagal gylį: 32dp per lygį
        float density = getContext().getResources().getDisplayMetrics().density;
        int indent = (int) (comment.getDepth() * 32 * density);
        int padding = (int) (8 * density);
        convertView.setPadding(padding + indent, padding, padding, padding);
        return convertView;
    }
}
