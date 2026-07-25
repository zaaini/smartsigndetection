package com.example.smartsignlanguage.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.smartsignlanguage.R
import com.example.smartsignlanguage.model.LanguageModel

class LanguageAdapter(
    private val list: MutableList<LanguageModel>,
    private val onItemClick: (LanguageModel, Int) -> Unit
) : RecyclerView.Adapter<LanguageAdapter.LanguageViewHolder>() {

    inner class LanguageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val imgFlag: ImageView = itemView.findViewById(R.id.imgFlag)
        val txtLanguage: TextView = itemView.findViewById(R.id.txtLanguage)
        val txtNative: TextView = itemView.findViewById(R.id.txtNative)
        val imgCheck: ImageView = itemView.findViewById(R.id.imgCheck)

        fun bind(model: LanguageModel, position: Int) {

            imgFlag.setImageResource(model.flagRes)
            txtLanguage.text = model.languageName
            txtNative.text = model.nativeName

            // show/hide selected icon
            imgCheck.visibility = if (model.isSelected) View.VISIBLE else View.GONE

            itemView.setOnClickListener {

                // unselect all
                for (item in list) item.isSelected = false

                // select current
                model.isSelected = true

                notifyDataSetChanged()

                onItemClick(model, position)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LanguageViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_language, parent, false)
        return LanguageViewHolder(view)
    }

    override fun onBindViewHolder(holder: LanguageViewHolder, position: Int) {
        holder.bind(list[position], position)
    }

    override fun getItemCount(): Int = list.size
}