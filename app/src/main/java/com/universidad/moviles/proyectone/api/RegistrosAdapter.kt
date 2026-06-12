package com.universidad.moviles.proyectone.api

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.universidad.moviles.proyectone.databinding.ItemRegistroBinding

class RegistrosAdapter : RecyclerView.Adapter<RegistrosAdapter.RegistroViewHolder>() {

    private val items = mutableListOf<Registro>()

    fun submitList(registros: List<Registro>) {
        items.clear()
        items.addAll(registros)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RegistroViewHolder {
        val binding = ItemRegistroBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RegistroViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RegistroViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class RegistroViewHolder(
        private val binding: ItemRegistroBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(registro: Registro) {
            binding.textRegistroId.text = "#${registro.id}"
            binding.textRegistroTitulo.text = registro.titulo
            binding.textRegistroContenido.text = registro.contenido
        }
    }
}
