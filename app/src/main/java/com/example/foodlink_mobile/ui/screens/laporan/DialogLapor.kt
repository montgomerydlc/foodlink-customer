package com.example.foodlink_mobile.ui.screens.laporan

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.data.AlasanLaporan

/** Formulir laporan. Tampil selama ada yang dilaporkan di [viewModel]. */
@Composable
fun DialogLapor(viewModel: LaporViewModel) {
    val isi = viewModel.formulir.collectAsStateWithLifecycle().value ?: return

    if (isi.terkirim != null) {
        AlertDialog(
            onDismissRequest = viewModel::tutup,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Laporan terkirim", fontWeight = FontWeight.SemiBold) },
            text = { Text(isi.terkirim) },
            confirmButton = { TextButton(onClick = viewModel::tutup) { Text("Tutup") } }
        )
        return
    }

    AlertDialog(
        onDismissRequest = viewModel::tutup,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Laporkan ${isi.nama}", fontWeight = FontWeight.SemiBold) },
        text = { IsiFormulir(isi, viewModel::pilihAlasan, viewModel::ubahKeterangan) },
        confirmButton = {
            TextButton(onClick = viewModel::kirim, enabled = isi.siapKirim) {
                if (isi.sedangMengirim) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(if (isi.sedangMengirim) "Mengirim" else "Kirim Laporan")
            }
        },
        dismissButton = { TextButton(onClick = viewModel::tutup) { Text("Batal") } }
    )
}

@Composable
private fun IsiFormulir(
    isi: LaporViewModel.Formulir,
    onPilih: (AlasanLaporan) -> Unit,
    onKeterangan: (String) -> Unit
) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Laporan diperiksa admin FoodLink. Nama Anda tidak ditampilkan ke toko.")
        Spacer(Modifier.height(8.dp))

        Column(modifier = Modifier.selectableGroup()) {
            AlasanLaporan.entries.forEach { alasan ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = isi.alasan == alasan,
                            enabled = !isi.sedangMengirim,
                            role = Role.RadioButton,
                            onClick = { onPilih(alasan) }
                        )
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = isi.alasan == alasan, onClick = null)
                    Spacer(Modifier.width(12.dp))
                    Text(alasan.label, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = isi.keterangan,
            onValueChange = onKeterangan,
            enabled = !isi.sedangMengirim,
            label = { Text(if (isi.wajibKeterangan) "Keterangan" else "Keterangan (opsional)") },
            shape = RoundedCornerShape(12.dp),
            minLines = 2,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth()
        )

        if (isi.galat != null) {
            Spacer(Modifier.height(8.dp))
            Text(isi.galat, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}
