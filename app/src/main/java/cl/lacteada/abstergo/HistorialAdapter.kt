package cl.lacteada.abstergo

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import cl.lacteada.abstergo.data.EventoAcceso
import cl.lacteada.abstergo.dominio.Iot

/** Una fila del historial: hora, persona y color según apertura o cierre. */
class HistorialAdapter : RecyclerView.Adapter<HistorialAdapter.Fila>() {

    private var datos: List<EventoAcceso> = emptyList()

    fun setDatos(nuevos: List<EventoAcceso>) {
        datos = nuevos
        notifyDataSetChanged()
    }

    class Fila(vista: View) : RecyclerView.ViewHolder(vista) {
        val barra: View = vista.findViewById(R.id.barraHistorial)
        val hora: TextView = vista.findViewById(R.id.horaHistorial)
        val nombre: TextView = vista.findViewById(R.id.nombreHistorial)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Fila =
        Fila(LayoutInflater.from(parent.context).inflate(R.layout.item_historial, parent, false))

    override fun getItemCount(): Int = datos.size

    override fun onBindViewHolder(holder: Fila, position: Int) {
        val evento = datos[position]
        val color = ContextCompat.getColor(
            holder.itemView.context,
            if (Iot.esApertura(evento.eventType)) R.color.exito else R.color.error,
        )

        holder.barra.background = GradientDrawable().apply {
            cornerRadius = holder.itemView.resources.displayMetrics.density * 3f
            setColor(color)
        }
        holder.hora.text = Iot.horaCorta(evento.occurredAt)
        holder.hora.setTextColor(color)
        holder.nombre.text = evento.userName ?: evento.sensorCode ?: "Desconocido"
    }
}
