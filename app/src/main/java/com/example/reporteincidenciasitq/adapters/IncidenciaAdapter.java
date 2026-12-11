package com.example.reporteincidenciasitq.adapters;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.reporteincidenciasitq.R;
import com.example.reporteincidenciasitq.models.Incidencia;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class IncidenciaAdapter extends RecyclerView.Adapter<IncidenciaAdapter.IncidenciaViewHolder> {

    public interface OnIncidenciaClickListener {
        void onIncidenciaClick(Incidencia incidencia);
        void onIncidenciaLongClick(Incidencia incidencia);
    }

    private final List<Incidencia> incidenciaList;
    private final OnIncidenciaClickListener listener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    public IncidenciaAdapter(List<Incidencia> incidenciaList, OnIncidenciaClickListener listener) {
        this.incidenciaList = incidenciaList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public IncidenciaViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_incidencia, parent, false);
        return new IncidenciaViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull IncidenciaViewHolder holder, int position) {
        Incidencia incidencia = incidenciaList.get(position);

        holder.tvTitulo.setText(incidencia.getTitulo() != null ? incidencia.getTitulo() : "Sin título");
        holder.tvEdificio.setText(incidencia.getEdificio() != null ? incidencia.getEdificio() : "Sin edificio");
        holder.tvUsuario.setText("Por: " + (incidencia.getUsuario_nombre() != null ? incidencia.getUsuario_nombre() : "Anónimo"));

        if (incidencia.getTimestamp() != null) {
            holder.tvFecha.setText(dateFormat.format(incidencia.getTimestamp()));
        } else {
            holder.tvFecha.setText("Reciente");
        }

        String estatus = incidencia.getEstatus() != null ? incidencia.getEstatus() : Incidencia.ESTATUS_PENDIENTE;
        holder.tvEstatus.setText(estatus);

        switch (estatus) {
            case Incidencia.ESTATUS_EN_PROCESO:
                holder.tvEstatus.setBackgroundColor(Color.parseColor("#FFC107"));
                holder.tvEstatus.setTextColor(Color.parseColor("#000000"));
                break;
            case Incidencia.ESTATUS_RESUELTO:
                holder.tvEstatus.setBackgroundColor(Color.parseColor("#388E3C"));
                holder.tvEstatus.setTextColor(Color.parseColor("#FFFFFF"));
                break;
            case Incidencia.ESTATUS_PENDIENTE:
            default:
                holder.tvEstatus.setBackgroundColor(Color.parseColor("#D32F2F"));
                holder.tvEstatus.setTextColor(Color.parseColor("#FFFFFF"));
                break;
        }

        holder.tvPrioridad.setText("Prioridad: " + (incidencia.getPrioridad() != null ? incidencia.getPrioridad() : "Media"));

        if (incidencia.getFotos() != null && !incidencia.getFotos().isEmpty()) {
            Glide.with(holder.itemView.getContext())
                    .load(incidencia.getFotos().get(0))
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .centerCrop()
                    .into(holder.imgThumbnail);
        } else {
            holder.imgThumbnail.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onIncidenciaClick(incidencia);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (listener != null) {
                listener.onIncidenciaLongClick(incidencia);
                return true;
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return incidenciaList.size();
    }

    static class IncidenciaViewHolder extends RecyclerView.ViewHolder {
        ImageView imgThumbnail;
        TextView tvTitulo, tvEdificio, tvUsuario, tvFecha, tvEstatus, tvPrioridad;

        public IncidenciaViewHolder(@NonNull View itemView) {
            super(itemView);
            imgThumbnail = itemView.findViewById(R.id.imgThumbnail);
            tvTitulo = itemView.findViewById(R.id.tvTitulo);
            tvEdificio = itemView.findViewById(R.id.tvEdificio);
            tvUsuario = itemView.findViewById(R.id.tvUsuario);
            tvFecha = itemView.findViewById(R.id.tvFecha);
            tvEstatus = itemView.findViewById(R.id.tvEstatus);
            tvPrioridad = itemView.findViewById(R.id.tvPrioridad);
        }
    }
}
