package com.tapelog.app.domain
import com.tapelog.app.data.local.WorkoutAnalyticsSetRow
import com.tapelog.app.data.local.WorkoutSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.ZoneId
class WorkoutAnalyticsCalculatorTest {
 private val now=1_735_689_600_000L
 @Test fun calculatesEffectiveVolumeAndPrimaryMuscleFrequency(){
  val rows=listOf(row(1,"Press banca","Pecho",60.0,10,now-1000),row(1,"Press banca","Pecho",60.0,8,now-500),row(2,"Sentadilla","Piernas",100.0,5,now-200),row(1,"Press banca","Pecho",20.0,15,now-100).copy(setType="WARMUP"))
  val sessions=listOf(session(1,now-3_600_000,now-1000),session(2,now-3_600_000,now-200))
  val result=WorkoutAnalyticsCalculator.calculate(rows,sessions,WorkoutAnalyticsPeriod.ALL,now,ZoneId.of("UTC"))
  assertEquals(2,result.sessions);assertEquals(3,result.effectiveSets);assertEquals(1580.0,result.volumeKg,0.001);assertEquals("Pecho",result.muscles.first().muscle);assertEquals(2,result.muscles.first().effectiveSets);assertEquals(1,result.muscles.first().sessions)
 }
 @Test fun filtersRowsOutsideSelectedPeriod(){
  val rows=listOf(row(1,"Press banca","Pecho",50.0,10,now-2*86_400_000L),row(2,"Press banca","Pecho",60.0,10,now-40*86_400_000L))
  val sessions=listOf(session(1,now-2*86_400_000L,now-2*86_400_000L),session(2,now-40*86_400_000L,now-40*86_400_000L))
  val result=WorkoutAnalyticsCalculator.calculate(rows,sessions,WorkoutAnalyticsPeriod.DAYS_7,now,ZoneId.of("UTC"))
  assertEquals(1,result.sessions);assertEquals(1,result.effectiveSets);assertEquals(500.0,result.volumeKg,0.001)
 }
 @Test fun returnsEmptySummaryWhenNoCompletedSetsExist(){val result=WorkoutAnalyticsCalculator.calculate(emptyList(),emptyList(),WorkoutAnalyticsPeriod.DAYS_30,now,ZoneId.of("UTC"));assertFalse(result.hasData)}
 private fun row(id:Long,name:String,muscle:String,weight:Double,reps:Int,at:Long)=WorkoutAnalyticsSetRow(id,now-10000,now,id,name,muscle,"EFFECTIVE",weight,reps,at)
 private fun session(id:Long,start:Long,end:Long)=WorkoutSessionEntity(id=id,startedAt=start,endedAt=end,status=WorkoutSessionEntity.STATUS_COMPLETED)
}
