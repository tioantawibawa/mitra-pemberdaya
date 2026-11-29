package id.bri.mitrapemberdaya.core.network

import id.bri.mitrapemberdaya.core.database.entity.VisitEntity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class PilotContractTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test fun `server bootstrap decodes to Room entities`() {
        val fixture = requireNotNull(javaClass.getResource("/pilot-snapshot.json")).readText()
        val snapshot = json.decodeFromString<PilotSnapshot>(fixture)
        assertEquals(1L, snapshot.partners.single().id)
        assertEquals(4, snapshot.debtors.size)
        assertEquals(12, snapshot.steps.size)
        assertTrue(snapshot.debtors.all { it.partnerId == 1L && it.activeAssignment })
        assertTrue(snapshot.updates.all { it.debtorId in snapshot.debtors.map { d -> d.id } })
    }

    @Test fun `outbox uses the server field names and stable identifiers`() {
        val record = VisitEntity(id=12345L, debtorId=2L, partnerId=1L, visitedAt=100L, createdAt=100L, updatedAt=100L)
        val payload = json.parseToJsonElement(json.encodeToString(PilotBatch(visits=listOf(record)))).jsonObject
        val visit = payload.getValue("visits").jsonArray.single().jsonObject
        assertEquals(12345L, visit.getValue("id").jsonPrimitive.long)
        assertEquals(2L, visit.getValue("debtorId").jsonPrimitive.long)
        assertEquals(100L, visit.getValue("updatedAt").jsonPrimitive.long)
        assertFalse(visit.getValue("verified").jsonPrimitive.boolean)
        assertTrue(payload.containsKey("followUps"))
        assertTrue(payload.containsKey("recommendations"))
    }
}
