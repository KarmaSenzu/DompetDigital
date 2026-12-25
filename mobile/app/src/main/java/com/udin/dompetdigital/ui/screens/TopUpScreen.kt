package com.udin.dompetdigital.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.udin.dompetdigital.R
import com.udin.dompetdigital.data.remote.TopUpOrderResponse
import com.udin.dompetdigital.data.repository.ApiResult
import com.udin.dompetdigital.data.repository.DompetRepository
import com.udin.dompetdigital.ui.components.BankChannelLogoBadge
import com.udin.dompetdigital.ui.components.DompetPrimaryButton
import com.udin.dompetdigital.ui.components.LuxuryGoldSideOrnament
import com.udin.dompetdigital.ui.theme.DompetColors
import com.udin.dompetdigital.util.RupiahFormatter
import kotlinx.coroutines.launch
import java.math.BigDecimal

private data class OpsiMetodeTopUp(
    val metode: String,
    val channel: String,
    val judul: String,
    val subjudul: String,
)

private val daftarMetodeTopUp = listOf(
    OpsiMetodeTopUp("va", "bni", "Bank BNI VA", "Virtual Account • Verifikasi otomatis"),
    OpsiMetodeTopUp("va", "mandiri", "Mandiri VA", "Virtual Account • Verifikasi otomatis"),
    OpsiMetodeTopUp("va", "cimb", "CIMB Niaga VA", "Virtual Account • Verifikasi otomatis"),
    OpsiMetodeTopUp("va", "bag", "Bank BAG VA", "Virtual Account • Verifikasi otomatis"),
    OpsiMetodeTopUp("qris", "qris", "QRIS", "Scan QR • Semua e-wallet & m-banking"),
)

private val daftarNominalGrid = listOf(
    "20000" to "20.000",
    "50000" to "50.000",
    "75000" to "75.000",
    "100000" to "100.000",
    "150000" to "150.000",
    "200000" to "200.000",
    "250000" to "250.000",
    "500000" to "500.000",
    "1000000" to "1.000.000",
)

/**
 * Layar Top Up Saldo bergaya modern fintech terang (terinspirasi Bank Sha & dompet digital modern)
 * dengan corak ornamen emas transparan di sisi samping, kartu pemilih Bank VA / QRIS berlogo resmi,
 * input nominal fleksibel + grid kartu koin 3 kolom, dan sheet daftar transaksi menunggu pembayaran.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopUpScreen(
    repository: DompetRepository,
    onKembali: () -> Unit,
    onOrderDibuat: (order: TopUpOrderResponse) -> Unit,
    onSesiHabis: () -> Unit,
) {
    var digitNominal by remember { mutableStateOf("100000") }
    var metodeTerpilih by remember { mutableStateOf(daftarMetodeTopUp.first()) }
    var loading by remember { mutableStateOf(false) }
    var pesanError by remember { mutableStateOf<String?>(null) }
    val orderPending by repository.orderPendingState.collectAsState()
    var tampilPilihMetode by remember { mutableStateOf(false) }
    var tampilOrderPending by remember { mutableStateOf(false) }
    var nominalSedangFokus by remember { mutableStateOf(false) }
    val fokusNominal = remember { FocusRequester() }
    val ribuanVisualTransformation = remember { RibuanVisualTransformation() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        when (repository.daftarOrderTopUp(page = 0, size = 10, paksaRefresh = false)) {
            is ApiResult.Sukses -> Unit
            ApiResult.SesiHabis -> onSesiHabis()
            is ApiResult.Gagal -> Unit
        }
    }

    val nominalAngka = digitNominal.toBigDecimalOrNull() ?: BigDecimal.ZERO

    Scaffold(
        containerColor = DompetColors.LightBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Top Up Saldo",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DompetColors.BlackText,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onKembali) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali",
                            tint = DompetColors.BlackText,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { tampilOrderPending = true }) {
                        if (orderPending.isNotEmpty()) {
                            BadgedBox(
                                badge = {
                                    Badge(containerColor = Color(0xFFD97706)) {
                                        Text(
                                            text = orderPending.size.toString(),
                                            color = DompetColors.White,
                                            fontSize = 10.sp,
                                        )
                                    }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                    contentDescription = "Tagihan Pending",
                                    tint = DompetColors.BlackText,
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                                contentDescription = "Tagihan Pending",
                                tint = DompetColors.BlackText,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DompetColors.LightBackground.copy(alpha = 0.94f),
                ),
            )
        },
        bottomBar = {
            Surface(
                color = DompetColors.White,
                shadowElevation = 10.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Total Top Up (${metodeTerpilih.judul})",
                            fontSize = 12.sp,
                            color = DompetColors.GreyText,
                        )
                        Text(
                            text = RupiahFormatter.format(nominalAngka),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = DompetColors.BlackText,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    DompetPrimaryButton(
                        text = "Bayar via ${metodeTerpilih.judul}",
                        loading = loading,
                        onClick = {
                            if (nominalAngka.compareTo(BigDecimal("10000")) < 0) {
                                pesanError = "Minimal top up adalah Rp 10.000"
                                return@DompetPrimaryButton
                            }
                            if (nominalAngka.compareTo(BigDecimal("10000000")) > 0) {
                                pesanError = "Maksimal top up per transaksi adalah Rp 10.000.000"
                                return@DompetPrimaryButton
                            }
                            loading = true
                            pesanError = null
                            scope.launch {
                                val hasil = repository.buatOrderTopUp(
                                    jumlah = nominalAngka,
                                    catatan = "Top Up via ${metodeTerpilih.judul}",
                                    metodePembayaran = metodeTerpilih.metode,
                                    channelPembayaran = metodeTerpilih.channel,
                                )
                                when (hasil) {
                                    is ApiResult.Sukses -> onOrderDibuat(hasil.data)
                                    is ApiResult.Gagal -> pesanError = hasil.pesan
                                    ApiResult.SesiHabis -> onSesiHabis()
                                }
                                loading = false
                            }
                        },
                    )
                }
            }
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            LuxuryGoldSideOrnament(opasitas = 0.14f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
            ) {
                // Banner info hangat bergaya kartu keemasan transparan di atas
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFFFFF4DC).copy(alpha = 0.92f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { tampilPilihMetode = true }
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_coin_gold),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Pilih Virtual Account Bank atau QRIS • Proses instan via iPaymu Sandbox",
                            color = Color(0xFF9A5B00),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color(0xFFD97706),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Kartu putih utama: pilih Metode Pembayaran & input Nominal (gaya Screenshot fintech)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = DompetColors.White,
                    shadowElevation = 2.dp,
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = "Metode Pembayaran",
                            fontSize = 12.sp,
                            color = DompetColors.GreyText,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { tampilPilihMetode = true }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BankChannelLogoBadge(channel = metodeTerpilih.channel)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = metodeTerpilih.judul,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DompetColors.BlackText,
                                )
                                Text(
                                    text = metodeTerpilih.subjudul,
                                    fontSize = 11.sp,
                                    color = DompetColors.GreyText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Ganti metode",
                                tint = DompetColors.GreyText,
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = DompetColors.BorderSubtle)
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Nominal Top Up",
                                fontSize = 12.sp,
                                color = DompetColors.GreyText,
                                fontWeight = FontWeight.Medium,
                            )
                            Surface(
                                modifier = Modifier.clickable { fokusNominal.requestFocus() },
                                shape = RoundedCornerShape(50.dp),
                                color = DompetColors.PurplePrimary.copy(alpha = 0.1f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        tint = DompetColors.PurplePrimary,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Ketik Sendiri",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DompetColors.PurplePrimary,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { fokusNominal.requestFocus() },
                            shape = RoundedCornerShape(14.dp),
                            color = DompetColors.LightBackground,
                            border = BorderStroke(
                                width = if (nominalSedangFokus) 1.5.dp else 1.dp,
                                color = if (nominalSedangFokus) Color(0xFFD4AF37) else DompetColors.BorderSubtle,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Rp",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DompetColors.GreyText,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (digitNominal.isEmpty()) {
                                        Text(
                                            text = "Masukkan nominal",
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = DompetColors.GreyText.copy(alpha = 0.65f),
                                        )
                                    }
                                    BasicTextField(
                                        value = digitNominal,
                                        onValueChange = { input ->
                                            pesanError = null
                                            val hanyaDigit = input.filter { it.isDigit() }
                                                .trimStart('0')
                                                .take(8)
                                            digitNominal = hanyaDigit
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        visualTransformation = ribuanVisualTransformation,
                                        cursorBrush = SolidColor(Color(0xFFD97706)),
                                        textStyle = TextStyle(
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DompetColors.BlackText,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(fokusNominal)
                                            .onFocusChanged { nominalSedangFokus = it.isFocused },
                                    )
                                }
                                if (digitNominal.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(DompetColors.GreyText.copy(alpha = 0.45f))
                                            .clickable {
                                                pesanError = null
                                                digitNominal = ""
                                                fokusNominal.requestFocus()
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Hapus nominal",
                                            tint = DompetColors.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Ketuk kolom di atas untuk nominal bebas (Rp 10.000 - Rp 10.000.000)",
                            fontSize = 11.sp,
                            color = DompetColors.GreyText,
                        )
                    }
                }

                if (!pesanError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = DompetColors.RedError.copy(alpha = 0.1f),
                    ) {
                        Text(
                            text = pesanError!!,
                            color = DompetColors.RedError,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Pilih Cepat Nominal",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DompetColors.BlackText,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Grid 3 kolom kartu nominal dengan ikon koin emas (gaya layar Top Up modern)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    daftarNominalGrid.chunked(3).forEach { baris ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            baris.forEach { (nilai, label) ->
                                val terpilih = digitNominal == nilai
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            pesanError = null
                                            digitNominal = nilai
                                        },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (terpilih) Color(0xFFFFFBF0) else DompetColors.White,
                                    border = if (terpilih) {
                                        BorderStroke(1.8.dp, Color(0xFFD4AF37))
                                    } else {
                                        BorderStroke(1.dp, DompetColors.BorderSubtle)
                                    },
                                    shadowElevation = if (terpilih) 3.dp else 1.dp,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 14.dp, horizontal = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DompetColors.BlackText,
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Isi Rp$label",
                                            fontSize = 11.sp,
                                            color = DompetColors.GreyText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Image(
                                            painter = painterResource(id = R.drawable.ic_coin_gold),
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (tampilPilihMetode) {
        ModalBottomSheet(
            onDismissRequest = { tampilPilihMetode = false },
            containerColor = DompetColors.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
            ) {
                Text(
                    text = "Pilih Bank / Metode Top Up",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DompetColors.BlackText,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pilih Virtual Account Bank atau QRIS iPaymu Sandbox",
                    fontSize = 12.sp,
                    color = DompetColors.GreyText,
                )
                Spacer(modifier = Modifier.height(16.dp))

                daftarMetodeTopUp.forEach { opsi ->
                    val aktif = opsi.channel == metodeTerpilih.channel
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clickable {
                                metodeTerpilih = opsi
                                pesanError = null
                                tampilPilihMetode = false
                            },
                        shape = RoundedCornerShape(16.dp),
                        color = if (aktif) Color(0xFFFFFBF0) else DompetColors.LightBackground,
                        border = if (aktif) BorderStroke(1.5.dp, Color(0xFFD4AF37)) else null,
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BankChannelLogoBadge(channel = opsi.channel)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = opsi.judul,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DompetColors.BlackText,
                                )
                                Text(
                                    text = opsi.subjudul,
                                    fontSize = 11.sp,
                                    color = DompetColors.GreyText,
                                )
                            }
                            if (aktif) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Terpilih",
                                    tint = Color(0xFFD4AF37),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (tampilOrderPending) {
        ModalBottomSheet(
            onDismissRequest = { tampilOrderPending = false },
            containerColor = DompetColors.White,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
            ) {
                Text(
                    text = "Menunggu Pembayaran",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DompetColors.BlackText,
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (orderPending.isEmpty()) {
                    Text(
                        text = "Tidak ada tagihan Top Up yang masih menunggu pembayaran.",
                        fontSize = 13.sp,
                        color = DompetColors.GreyText,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    orderPending.forEach { order ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                                .clickable {
                                    tampilOrderPending = false
                                    onOrderDibuat(order)
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = DompetColors.LightBackground,
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BankChannelLogoBadge(channel = order.channelPembayaran ?: "qris")
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = RupiahFormatter.format(order.jumlah),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DompetColors.BlackText,
                                    )
                                    Text(
                                        text = "Trx ID: ${order.gatewayTransactionId ?: "-"}",
                                        fontSize = 11.sp,
                                        color = DompetColors.GreyText,
                                    )
                                }
                                Text(
                                    text = "Lihat",
                                    color = DompetColors.PurplePrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Memformat input angka mentah menjadi tampilan ribuan bertitik (misal 125000 -> 125.000)
 * tanpa mengganggu posisi kursor saat user mengetik nominal kustom.
 */
private class RibuanVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        if (digits.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }

        val builder = StringBuilder()
        val origToTrans = IntArray(digits.length + 1)
        val transToOrig = mutableListOf(0)
        val n = digits.length

        for (i in 0 until n) {
            origToTrans[i] = builder.length
            builder.append(digits[i])
            transToOrig.add(i + 1)
            val remaining = n - 1 - i
            if (remaining > 0 && remaining % 3 == 0) {
                builder.append('.')
                transToOrig.add(i + 1)
            }
        }
        origToTrans[n] = builder.length
        val formatted = builder.toString()

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, n)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transToOrig[offset.coerceIn(0, formatted.length)]
            }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}
