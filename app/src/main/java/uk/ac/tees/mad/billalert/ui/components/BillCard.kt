package uk.ac.tees.mad.billalert.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uk.ac.tees.mad.billalert.data.model.Bill
import uk.ac.tees.mad.billalert.data.model.BillCategory
import uk.ac.tees.mad.billalert.ui.theme.BillAlertTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun BillCard(
    bill: Bill,
    onEditClick: (String) -> Unit,
    onMarkPaid: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val dueDate      = runCatching { LocalDate.parse(bill.dueDate) }.getOrNull()
    val today        = LocalDate.now()
    val daysUntilDue = dueDate?.let { ChronoUnit.DAYS.between(today, it) } ?: 999L

    val (urgencyColor, urgencyLabel) = when {
        bill.isPaid          -> Color(0xFF059669) to "Paid"
        daysUntilDue < 0     -> Color(0xFFDC2626) to "Overdue"
        daysUntilDue <= 3    -> Color(0xFFEA580C) to "Due soon"
        daysUntilDue <= 7    -> Color(0xFFCA8A04) to "This week"
        else                 -> Color(0xFF2563EB) to "Upcoming"
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onEditClick(bill.id) },
        shape  = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Category emoji badge
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(urgencyColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Text(bill.category.emoji(), fontSize = 22.sp)
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text  = bill.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text  = bill.category.displayName(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape  = RoundedCornerShape(50),
                        color  = urgencyColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = urgencyLabel,
                            color = urgencyColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text  = dueDate?.format(DateTimeFormatter.ofPattern("dd MMM yyyy")) ?: bill.dueDate,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text  = "₹%.2f".format(bill.amount),
                    fontWeight = FontWeight.Bold,
                    fontSize   = 16.sp,
                    color      = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(8.dp))
                IconButton(
                    onClick = { onMarkPaid(bill.id, !bill.isPaid) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = if (bill.isPaid) Icons.Default.CheckCircle
                        else Icons.Default.RadioButtonUnchecked,
                        contentDescription = "Mark paid",
                        tint = if (bill.isPaid) Color(0xFF059669) else Color.Gray,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}

@Preview
@Composable
fun BillCardPreview() {
    BillAlertTheme {
        Column(modifier = Modifier.padding(16.dp)) {
            BillCard(
                bill = Bill(
                    id = "1", title = "Electricity Bill", category = BillCategory.ELECTRICITY,
                    amount = 1250.0, dueDate = LocalDate.now().plusDays(2).toString(), isPaid = false
                ),
                onEditClick = {}, onMarkPaid = { _, _ -> }
            )
            Spacer(Modifier.height(8.dp))
            BillCard(
                bill = Bill(
                    id = "2", title = "Rent", category = BillCategory.RENT,
                    amount = 15000.0, dueDate = LocalDate.now().minusDays(1).toString(), isPaid = false
                ),
                onEditClick = {}, onMarkPaid = { _, _ -> }
            )
            Spacer(Modifier.height(8.dp))
            BillCard(
                bill = Bill(
                    id = "3", title = "Internet", category = BillCategory.INTERNET,
                    amount = 899.0, dueDate = LocalDate.now().plusDays(10).toString(), isPaid = true
                ),
                onEditClick = {}, onMarkPaid = { _, _ -> }
            )
        }
    }
}