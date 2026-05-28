package com.example.bluetooth.adapter;

import android.content.Context;
import android.media.Image;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.bluetooth.R;
import com.example.bluetooth.model.DeviceModel;

import java.util.List;

public class BluetoothDeviceAdapter extends RecyclerView.Adapter<BluetoothDeviceAdapter.DeviceViewHolder> {
    Context context;
    List<DeviceModel> dataset;
    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(DeviceModel device);
    }

    public BluetoothDeviceAdapter(Context context, List<DeviceModel> dataset, OnItemClickListener listener) {
        this.context = context;
        this.dataset = dataset;
        this.listener = listener;
    }

    @NonNull
    @Override
    public DeviceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new DeviceViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.list_view_items, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull DeviceViewHolder holder, int position) {
        DeviceModel model = dataset.get(position);
        holder.imageView.setImageResource(model.getImageId());
        holder.nameTextView.setText(model.getName());
        holder.addressTextView.setText(model.getAddress());
    }

    @Override
    public int getItemCount() {
        return dataset.size();
    }

    public static class DeviceViewHolder extends RecyclerView.ViewHolder{
        ImageView imageView;
        TextView nameTextView;
        TextView addressTextView;
        public DeviceViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.image_view_icon);
            nameTextView = itemView.findViewById(R.id.text_view_device_name);
            addressTextView = itemView.findViewById(R.id.text_view_device_address);
        }
    }
}
