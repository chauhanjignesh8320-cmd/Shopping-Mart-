package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.REFERRAL_BONUS_POINTS
import com.example.data.ReferralClaim
import com.example.data.ReferralStatus
import com.example.data.UserWallet
import com.example.ui.theme.AmberGoldBg
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.CardWhite
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBg
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MagentaAccent
import com.example.ui.theme.PlumDeep
import com.example.ui.theme.PlumPrimary
import com.example.ui.theme.ProfitEmerald
import com.example.ui.theme.ProfitEmeraldBg
import com.example.ui.theme.SoftSurface
import com.example.ui.theme.SpaceGroteskMono

@Composable
fun ReferEarnScreen(
    storeName: String,
    isAdmin: Boolean,
    wallet: UserWallet?,
    myReferralClaim: ReferralClaim?,
    allReferrals: List<ReferralClaim>,
    onCodeCopied: () -> Unit,
    onSubmitReferralCode: (code: String, onDone: () -> Unit) -> Unit,
    onApproveReferral: (ReferralClaim) -> Unit,
    onRejectReferral: (String) -> Unit,
    onBackToShop: () -> Unit
) {
    BackHandler(onBack = onBackToShop)
    val context = LocalContext.current
    var codeInput by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    val myCode = wallet?.referralCode.orEmpty()
    val rewardPts = wallet?.rewardPoints ?: 0L
    val totalRefs = wallet?.totalReferrals ?: 0L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(listOf(PlumDeep, PlumPrimary, MagentaAccent))
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("REFER & EARN", color = Color.White.copy(alpha = 0.88f), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Earn $REFERRAL_BONUS_POINTS pts per friend!",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 22.sp
                        )
                        Text(
                            text = "1 Reward Point = ₹1 store discount on your orders",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Stars, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Your Balance", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                                    }
                                    Text(
                                        text = "$rewardPts pts (₹$rewardPts)",
                                        color = Color.White,
                                        fontFamily = SpaceGroteskMono,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 17.sp
                                    )
                                }
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.People, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Friends Joined", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                                    }
                                    Text(
                                        text = totalRefs.toString(),
                                        color = Color.White,
                                        fontFamily = SpaceGroteskMono,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 17.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // My Referral Code Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderWarm)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("YOUR REFERRAL CODE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = SoftSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, PlumPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (myCode.isBlank()) "Loading..." else myCode,
                            fontFamily = SpaceGroteskMono,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp,
                            color = PlumDeep,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (myCode.isNotBlank()) {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Referral Code", myCode))
                                    onCodeCopied()
                                }
                            },
                            enabled = myCode.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_referral_code_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                if (myCode.isNotBlank()) {
                                    val msg = "Join $storeName and get $REFERRAL_BONUS_POINTS Reward Points (₹$REFERRAL_BONUS_POINTS discount)! Enter my referral code: $myCode inside the Refer tab."
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, msg)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Referral Code"))
                                }
                            },
                            enabled = myCode.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = ProfitEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_referral_code_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Enter Friend's Referral Code Card (for customers or anyone who hasn't claimed yet)
        if (!isAdmin) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderWarm)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("HAVE A FRIEND'S CODE?", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
                        Spacer(modifier = Modifier.height(6.dp))
                        if (myReferralClaim != null) {
                            val st = ReferralStatus.fromRaw(myReferralClaim.status)
                            val (bg, fg) = when (st) {
                                ReferralStatus.PENDING -> AmberGoldBg to Color(0xFFB45309)
                                ReferralStatus.APPROVED -> ProfitEmeraldBg to ProfitEmerald
                                ReferralStatus.REJECTED -> DangerRedBg to DangerRed
                            }
                            Surface(color = bg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Code ${myReferralClaim.referralCode} • ${st.label}",
                                            color = fg,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Text(
                                            text = "Referred by ${myReferralClaim.referrerName}",
                                            color = InkSecondary,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Enter a friend's referral code once to earn $REFERRAL_BONUS_POINTS Reward Points after store owner approval.",
                                color = InkSecondary,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = { raw ->
                                    codeInput = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(16)
                                },
                                label = { Text("Enter Referral Code (e.g. MM123ABC)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("referral_code_input")
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    isSubmitting = true
                                    onSubmitReferralCode(codeInput) {
                                        isSubmitting = false
                                        codeInput = ""
                                    }
                                },
                                enabled = !isSubmitting && codeInput.length >= 6,
                                colors = ButtonDefaults.buttonColors(containerColor = PlumPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("apply_referral_code_button")
                            ) {
                                Text(if (isSubmitting) "Checking..." else "Apply Code & Claim Bonus", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Admin Referral Moderation Queue
        if (isAdmin) {
            item {
                val pendingCount = allReferrals.count { it.status == ReferralStatus.PENDING.name }
                Text(
                    text = "ADMIN REFERRAL APPROVALS ($pendingCount Pending)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PlumDeep,
                    modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                )
            }
            if (allReferrals.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardWhite),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Text(
                            text = "When customers apply a friend's referral code, it appears here so you can approve and credit +$REFERRAL_BONUS_POINTS pts to both users.",
                            color = InkSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(allReferrals, key = { it.referredUid }) { claim ->
                    val st = ReferralStatus.fromRaw(claim.status)
                    val (bg, fg) = when (st) {
                        ReferralStatus.PENDING -> AmberGoldBg to Color(0xFFB45309)
                        ReferralStatus.APPROVED -> ProfitEmeraldBg to ProfitEmerald
                        ReferralStatus.REJECTED -> DangerRedBg to DangerRed
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardWhite),
                        border = BorderStroke(1.dp, BorderWarm)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${claim.referredName} used ${claim.referralCode}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = InkPrimary
                                )
                                Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
                                    Text(
                                        text = st.name,
                                        color = fg,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Referrer: ${claim.referrerName} • Bonus: +${claim.bonusPoints} pts each",
                                fontSize = 12.sp,
                                color = InkSecondary
                            )
                            if (st == ReferralStatus.PENDING) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onApproveReferral(claim) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ProfitEmerald),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("approve_referral_${claim.referredUid}")
                                    ) {
                                        Text("Approve (+${claim.bonusPoints} pts)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    OutlinedButton(
                                        onClick = { onRejectReferral(claim.referredUid) },
                                        border = BorderStroke(1.dp, DangerRed),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Reject", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
