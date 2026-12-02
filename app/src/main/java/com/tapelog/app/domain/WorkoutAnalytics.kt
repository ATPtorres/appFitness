package com.tapelog.app.domain
import com.tapelog.app.data.local.WorkoutAnalyticsSetRow
import com.tapelog.app.data.local.WorkoutSessionEntity
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek
import java.util.Locale
enum class WorkoutAnalyticsPeriod(val label:String,val days:Int?){DAYS_7("7 días",7),DAYS_30("30 días",30),DAYS_90("90 días",90),ALL("Todo",null)}
data class MuscleAnalytics(val muscle:String,val effectiveSets:Int,val volumeKg:Double,val sessions:Int)
data class WeeklyWorkoutTrend(val weekStartMillis:Long,val label:String,val effectiveSets:Int,val volumeKg:Double)
data class ExerciseStrengthBest(val exerciseName:String,val estimatedOneRmKg:Double,val weightKg:Double,val repetitions:Int)
data class WorkoutAnalyticsSummary(val sessions:Int=0,val effectiveSets:Int=0,val volumeKg:Double=0.0,val averageDurationMinutes:Double?=null,val muscles:List<MuscleAnalytics> = emptyList(),val weeklyTrend:List<WeeklyWorkoutTrend> = emptyList(),val strengthBests:List<ExerciseStrengthBest> = emptyList(),val hasData:Boolean=false)
object WorkoutAnalyticsCalculator {
 private const val DAY_MILLIS=86_400_000L
 fun calculate(rows:List<WorkoutAnalyticsSetRow>,sessions:List<WorkoutSessionEntity>,period:WorkoutAnalyticsPeriod,nowMillis:Long=System.currentTimeMillis(),zoneId:ZoneId=ZoneId.systemDefault()):WorkoutAnalyticsSummary {
  val cutoff=period.days?.let{nowMillis-it*DAY_MILLIS}
  val selectedRows=rows.filter{row->val timestamp=row.completedAt?:row.endedAt?:row.startedAt;(cutoff==null||timestamp>=cutoff)&&row.setType=="EFFECTIVE"}
  val completedSessions=sessions.filter{it.status==WorkoutSessionEntity.STATUS_COMPLETED&&(cutoff==null||(it.endedAt?:it.startedAt)>=cutoff)}
  fun volume(row:WorkoutAnalyticsSetRow):Double {val w=row.weightKg;val r=row.repetitions;return if(w!=null&&r!=null&&w.isFinite()&&w>=0.0&&r>0)w*r else 0.0}
  val durations=completedSessions.mapNotNull{s->s.endedAt?.let{end->(end-s.startedAt-s.totalPausedMillis).coerceAtLeast(0L)/60_000.0}}
  val muscles=selectedRows.groupBy{it.primaryMuscle?.trim()?.takeIf(String::isNotEmpty)?:"Sin clasificar"}.map{(muscle,list)->MuscleAnalytics(muscle,list.size,list.sumOf(::volume),list.map{it.sessionId}.distinct().size)}.sortedWith(compareByDescending<MuscleAnalytics>{it.effectiveSets}.thenBy{it.muscle.lowercase(Locale.ROOT)})
  val weekly=selectedRows.groupBy{row->Instant.ofEpochMilli(row.completedAt?:row.endedAt?:row.startedAt).atZone(zoneId).toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))}.toSortedMap()
  val trend=weekly.map{(week,list)->WeeklyWorkoutTrend(week.atStartOfDay(zoneId).toInstant().toEpochMilli(),"%02d/%02d".format(Locale.getDefault(),week.dayOfMonth,week.monthValue),list.size,list.sumOf(::volume))}.takeLast(8)
  val bests=selectedRows.mapNotNull{row->val w=row.weightKg;val r=row.repetitions;if(w==null||r==null||!w.isFinite()||w<=0.0||r !in 1..30)null else ExerciseStrengthBest(row.exerciseName,w*(1.0+r/30.0),w,r)}.groupBy{it.exerciseName}.mapNotNull{(_,attempts)->attempts.maxByOrNull{it.estimatedOneRmKg}}.sortedByDescending{it.estimatedOneRmKg}.take(8)
  return WorkoutAnalyticsSummary(completedSessions.size,selectedRows.size,selectedRows.sumOf(::volume),durations.takeIf{it.isNotEmpty()}?.average(),muscles,trend,bests,selectedRows.isNotEmpty()||completedSessions.isNotEmpty())
 }
}
