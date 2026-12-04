package com.example.finalproject

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

class StudentHomeActivity : AppCompatActivity() {
    private val selected = Calendar.getInstance()
    private val keyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private lateinit var db: DatabaseHelper
    private var sectionId = -1L
    private lateinit var courses: LinearLayout
    private lateinit var legend: LinearLayout
    private lateinit var calendarGrid: GridLayout
    private lateinit var donut: DonutChartView
    private lateinit var profileImage: ImageView
    private lateinit var profileInitial: TextView
    private lateinit var photoPicker: ActivityResultLauncher<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AuthSession.isLoggedIn(this) || AuthSession.getRole(this) != "student") { AuthSession.logOut(this); return }
        setContentView(R.layout.activity_student_home); db = DatabaseHelper(this)
        courses=findViewById(R.id.studentCourses);legend=findViewById(R.id.studentLegend);calendarGrid=findViewById(R.id.studentCalendar);donut=findViewById(R.id.studentDonut);profileImage=findViewById(R.id.studentProfileImage);profileInitial=findViewById(R.id.studentProfileInitial)
        photoPicker=registerForActivityResult(ActivityResultContracts.GetContent()){uri->if(uri!=null&&ProfileAvatar.save(this,"student",uri))ProfileAvatar.show(this,"student",profileImage,profileInitial)}
        ProfileAvatar.show(this,"student",profileImage,profileInitial)
        findViewById<View>(R.id.studentProfileAvatar).setOnClickListener{AlertDialog.Builder(this).setTitle("Change Profile Picture").setPositiveButton("Choose photo"){_,_->photoPicker.launch("image/*")}.setNegativeButton("Cancel",null).show()}
        findViewById<View>(R.id.btnStudentLogout).setOnClickListener{AuthSession.logOut(this)};findViewById<View>(R.id.studentCourseSwitcher).setOnClickListener{showCoursePicker()}
        findViewById<View>(R.id.studentPrev).setOnClickListener{selected.add(Calendar.MONTH,-1);refresh()};findViewById<View>(R.id.studentNext).setOnClickListener{selected.add(Calendar.MONTH,1);refresh()}
        db.getEnrolledSections("student").firstOrNull()?.let{sectionId=it.id};refresh()
    }
    private fun dp(v:Int)=(v*resources.displayMetrics.density).roundToInt()
    private fun shape(color:Int,radius:Int)=GradientDrawable().apply{setColor(ContextCompat.getColor(this@StudentHomeActivity,color));cornerRadius=dp(radius).toFloat()}
    private fun text(value:String,size:Int,bold:Boolean)=TextView(this).apply{text=value;textSize=size.toFloat();setTextColor(ContextCompat.getColor(this@StudentHomeActivity,R.color.canvas_dark));if(bold)setTypeface(null,android.graphics.Typeface.BOLD)}
    private fun showCoursePicker(){val enrolled=db.getEnrolledSections("student");if(enrolled.isEmpty())return;AlertDialog.Builder(this).setTitle("Select course").setItems(enrolled.map{it.name}.toTypedArray()){_,index->sectionId=enrolled[index].id;refresh()}.show()}
    private fun studentId()=if(sectionId>0)db.getStudentId(sectionId,"student") else -1L
    private fun refresh(){val enrolled=db.getEnrolledSections("student");if(sectionId>0&&studentId()<0)sectionId=enrolled.firstOrNull()?.id?:-1;val name=enrolled.firstOrNull{it.id==sectionId}?.name?:"Your dashboard";findViewById<TextView>(R.id.studentCourseSwitcher).text=name+if(enrolled.size>1)" ▾" else "";renderCourses(enrolled);findViewById<TextView>(R.id.studentMonth).text=SimpleDateFormat("MMMM yyyy",Locale.getDefault()).format(selected.time);renderCalendar();renderSelectedDay();renderBreakdown()}
    private fun renderCourses(enrolled:List<Section>){courses.removeAllViews();if(enrolled.isEmpty()){courses.addView(text("You are not enrolled in a course yet. Ask your teacher to enroll your registered account.",14,false).apply{setTextColor(ContextCompat.getColor(this@StudentHomeActivity,R.color.canvas_text_light));setPadding(dp(18),dp(18),dp(18),dp(18));background=shape(R.color.white,20)});return};enrolled.forEach{section->val card=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(18),dp(18),dp(18));background=shape(if(section.id==sectionId)R.color.mint_soft else R.color.gold_soft,20)};courses.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(10)});card.addView(text(section.name,17,true));val id=db.getStudentId(section.id,"student");val status=db.getStatus(id,keyFormat.format(selected.time));card.addView(text("Teacher  ·  "+statusName(status),13,false).apply{setTextColor(ContextCompat.getColor(this@StudentHomeActivity,statusColor(status)));background=shape(statusFill(status),50);setPadding(dp(10),dp(5),dp(10),dp(5))});card.setOnClickListener{sectionId=section.id;refresh()}}}
    private fun statusName(s:Int)=if(s==1)"Present" else if(s==3)"Absent" else if(s==2)"Late" else "Unmarked"
    private fun statusColor(s:Int)=if(s==1)R.color.status_present else if(s==3)R.color.status_absent else if(s==2)R.color.status_late else R.color.status_none
    private fun statusFill(s:Int)=if(s==1)R.color.status_present_fill else if(s==3)R.color.status_absent_fill else if(s==2)R.color.status_late_fill else R.color.status_none_fill
    private fun renderCalendar(){calendarGrid.removeAllViews();arrayOf("S","M","T","W","T","F","S").forEach{calendarGrid.addView(text(it,12,true).apply{gravity=Gravity.CENTER;setTextColor(ContextCompat.getColor(this@StudentHomeActivity,R.color.canvas_text_light))},GridLayout.LayoutParams(GridLayout.spec(0),GridLayout.spec(GridLayout.UNDEFINED,1f)))};val first=(selected.clone() as Calendar).apply{set(Calendar.DAY_OF_MONTH,1)};val offset=first.get(Calendar.DAY_OF_WEEK)-1;val length=first.getActualMaximum(Calendar.DAY_OF_MONTH);val id=studentId();for(slot in 0 until offset+length){val day=slot-offset+1;val cell=FrameLayout(this);calendarGrid.addView(cell,GridLayout.LayoutParams().apply{width=0;height=dp(46);columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f)});if(day<1)continue;val date=(first.clone() as Calendar).apply{set(Calendar.DAY_OF_MONTH,day)};val status=if(id>0)db.getStatus(id,keyFormat.format(date.time))else 0;val badge=text(day.toString(),13,day==selected.get(Calendar.DAY_OF_MONTH)).apply{gravity=Gravity.CENTER;setTextColor(ContextCompat.getColor(this@StudentHomeActivity,statusColor(status)));background=shape(statusFill(status),50);contentDescription=SimpleDateFormat("MMMM d",Locale.getDefault()).format(date.time)+", "+statusName(status)};if(day==selected.get(Calendar.DAY_OF_MONTH))(badge.background as GradientDrawable).setStroke(dp(2),ContextCompat.getColor(this,R.color.brand_green));cell.addView(badge,FrameLayout.LayoutParams(dp(36),dp(36),Gravity.CENTER));badge.setOnClickListener{selected.timeInMillis=date.timeInMillis;refresh()}}}
    private fun renderSelectedDay(){findViewById<TextView>(R.id.studentSelectedDay).text=SimpleDateFormat("EEEE, MMM d, yyyy",Locale.getDefault()).format(selected.time);val status=if(studentId()>0)db.getStatus(studentId(),keyFormat.format(selected.time))else 0;findViewById<TextView>(R.id.studentSelectedStatus).apply{text=(if(status==1)"✓" else if(status==3)"✕" else if(status==2)"!" else "—")+"  "+statusName(status);setTextColor(ContextCompat.getColor(this@StudentHomeActivity,statusColor(status)));background=shape(statusFill(status),50)}}
    private fun renderBreakdown(){val counts=IntArray(4);val id=studentId();if(id>0){val date=selected.clone() as Calendar;date.set(Calendar.DAY_OF_MONTH,1);for(day in 1..date.getActualMaximum(Calendar.DAY_OF_MONTH)){date.set(Calendar.DAY_OF_MONTH,day);if(date.get(Calendar.DAY_OF_WEEK)==Calendar.SATURDAY||date.get(Calendar.DAY_OF_WEEK)==Calendar.SUNDAY)continue;val s=db.getStatus(id,keyFormat.format(date.time));counts[if(s==1)0 else if(s==3)1 else if(s==2)2 else 3]++}};findViewById<TextView>(R.id.studentPresent).text=counts[0].toString();findViewById<TextView>(R.id.studentAbsent).text=counts[1].toString();findViewById<TextView>(R.id.studentLate).text=counts[2].toString();donut.setValues(counts[0],counts[1],counts[2],counts[3]);legend.removeAllViews();val names=arrayOf("Present","Absent","Late","Unmarked");val colors=intArrayOf(R.color.status_present,R.color.status_absent,R.color.status_late,R.color.status_none);val total=counts.sum();counts.forEachIndexed{i,value->legend.addView(text("● "+names[i]+"  "+(if(total==0)0 else(100f*value/total).roundToInt())+"% ("+value+")",13,true).apply{setTextColor(ContextCompat.getColor(this@StudentHomeActivity,colors[i]));setPadding(0,dp(5),0,dp(5))})}}
    override fun onDestroy(){if(::db.isInitialized)db.close();super.onDestroy()}
}
