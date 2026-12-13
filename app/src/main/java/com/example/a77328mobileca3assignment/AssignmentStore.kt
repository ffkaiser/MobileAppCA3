package com.example.a77328mobileca3assignment

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import java.math.BigDecimal

private data class Customer(val id: Long, val name: String, val location: String, val balance: Double) {
    fun fields() = mapOf("id" to id, "name" to name, "location" to location, "balance" to balance)
}

private val initialCustomers = listOf(
    Customer(1, "ABC", "Dublin", 100.00),
    Customer(2, "XYZ", "Dublin", 200.00),
    Customer(3, "DEF", "Cork", 50.00),
    Customer(4, "HIJ", "Limerick", 500.00)
)

internal class AssignmentStore(private val db: FirebaseFirestore) {
    private val customers = db.collection("Customers")
    private val counter = db.collection("AssignmentMetadata").document("customers")
    val samples = db.collection("AccelerationSamples")

    fun seedCustomers() = db.runTransaction { transaction ->
        val missing = initialCustomers.filter { customer ->
            !transaction.get(customers.document(customer.id.toString())).exists()
        }
        missing.forEach { customer ->
            transaction.set(customers.document(customer.id.toString()), customer.fields())
        }
        Unit
    }

    fun addCustomer(name: String, location: String, balance: Double) =
        db.runTransaction { transaction ->
            val lastId = transaction.get(counter).getLong("lastId") ?: initialCustomers.last().id
            var id = Math.incrementExact(lastId.coerceAtLeast(initialCustomers.last().id))
            var document = customers.document(id.toString())
            while (transaction.get(document).exists()) {
                id = Math.incrementExact(id)
                document = customers.document(id.toString())
            }
            transaction.set(document, Customer(id, name, location, balance).fields())
            transaction.set(counter, mapOf("lastId" to id))
            id
        }

    fun totalBalance() = customers.get(Source.SERVER).onSuccessTask { snapshot ->
        val total = snapshot.documents.fold(BigDecimal.ZERO) { sum, customer ->
            val balance = requireNotNull(customer.getDouble("balance")) {
                "Missing balance for customer ${customer.id}"
            }
            sum.add(BigDecimal.valueOf(balance))
        }
        com.google.android.gms.tasks.Tasks.forResult(total)
    }

    fun capture(value: Double) = samples.document().set(
        mapOf("value" to value, "capturedAt" to FieldValue.serverTimestamp())
    )
}
