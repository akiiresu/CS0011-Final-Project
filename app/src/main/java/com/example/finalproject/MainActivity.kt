package com.example.finalproject

import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.*
import android.graphics.drawable.GradientDrawable
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity(), StudentAdapter.Listener {
    private lateinit var db: DatabaseHelper
    private lateinit var adapter: StudentAdapter
    private val cal = Calendar.getInstance()
    private val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFmt = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault())
    private lateinit var tvDate: TextView
    private lateinit var tvPresent: TextView
    private lateinit var tvLate: TextView
    private lateinit var tvAbsent: TextView
    private lateinit var tvClasses: TextView
    private lateinit var calendarView: GridLayout
    private lateinit var sectionCards: LinearLayout
    private lateinit var daySessions: LinearLayout
    private lateinit var statsLegend: LinearLayout
    private lateinit var fabMenu: LinearLayout
    private lateinit var donutChart: DonutChartView
    private lateinit var profileImage: ImageView
    private lateinit var profileInitial: TextView
    private lateinit var fabScrim: View
    private lateinit var emptyState: View
    private lateinit var summaryRow: View
    private lateinit var fab: View
    private var fabOpen = false
    private var currentSectionId = -1L
    private lateinit var photoPicker: ActivityResultLauncher<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AuthSession.isLoggedIn(this) || AuthSession.getRole(this) != "teacher") { AuthSession.logOut(this); return }
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val bars: Insets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom); insets
        }
        db = DatabaseHelper(this)
        val toolbar: MaterialToolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar); toolbar.setOnClickListener { showSectionPicker() }
        tvDate = findViewById(R.id.tvDate); tvPresent = findViewById(R.id.tvPresent); tvLate = findViewById(R.id.tvLate); tvAbsent = findViewById(R.id.tvAbsent); tvClasses = findViewById(R.id.tvClasses)
        calendarView = findViewById(R.id.calendarView); sectionCards = findViewById(R.id.sectionCards); daySessions = findViewById(R.id.daySessions); statsLegend = findViewById(R.id.statsLegend); donutChart = findViewById(R.id.donutChart); fabMenu = findViewById(R.id.fabMenu); fabScrim = findViewById(R.id.fabScrim)
        profileImage = findViewById(R.id.profileImage); profileInitial = findViewById(R.id.profileInitial)
        photoPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null && ProfileAvatar.save(this, "teacher", uri)) ProfileAvatar.show(this, "teacher", profileImage, profileInitial) }
        ProfileAvatar.show(this, "teacher", profileImage, profileInitial)
        findViewById<View>(R.id.profileAvatar).setOnClickListener { AlertDialog.Builder(this).setTitle("Change Profile Picture").setPositiveButton("Choose photo") { _, _ -> photoPicker.launch("image/*") }.setNegativeButton("Cancel", null).show() }
        emptyState = findViewById(R.id.emptyState); summaryRow = findViewById(R.id.summaryRow); fab = findViewById(R.id.fabEnroll)
        findViewById<RecyclerView>(R.id.recycler).also { it.layoutManager = LinearLayoutManager(this); adapter = StudentAdapter(this); it.adapter = adapter }
        findViewById<View>(R.id.tvPrev).setOnClickListener { changeDay(-1) }; findViewById<View>(R.id.tvNext).setOnClickListener { changeDay(1) }; findViewById<View>(R.id.btnEnrollEmpty).setOnClickListener { showEnrollDialog() }
        fab.setOnClickListener { toggleFab() }; fabScrim.setOnClickListener { toggleFab() }; setupFabMenu(); initSections()
    }
    private fun initSections() { val sections=db.getSections(); if(sections.isEmpty()){renderSections(sections);showNewSectionDialog(true)}else{currentSectionId=sections[0].id;updateSectionTitle();refresh()} }
    private fun updateSectionTitle() { supportActionBar?.let{bar->db.getSections().firstOrNull{it.id==currentSectionId}?.let{bar.title=it.name+" ▾";bar.subtitle="Tap to switch section"}?:run{bar.title="Attendance";bar.subtitle=null}} }
    private fun showSectionPicker() { val sections=db.getSections();val labels=sections.map{it.name}+"＋ New section…";AlertDialog.Builder(this).setTitle("Select Section").setItems(labels.toTypedArray()){_,which->if(which==sections.size)showNewSectionDialog(false)else{currentSectionId=sections[which].id;updateSectionTitle();refresh()}}.setNeutralButton("Delete Section…"){_,_->confirmDeleteSection()}.show() }
    private fun showNewSectionDialog(force:Boolean){val input=EditText(this).apply{hint="e.g. Grade 10 – Rizal";inputType=InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS};val builder=AlertDialog.Builder(this).setTitle("New Section").setView(input).setPositiveButton("Create"){_,_->val name=input.text.toString().trim();if(name.isEmpty()){if(force)showNewSectionDialog(true);return@setPositiveButton};db.addSection(name).takeIf{it>0}?.let{currentSectionId=it;updateSectionTitle();refresh()}};if(!force)builder.setNegativeButton("Cancel",null);builder.setCancelable(!force).show()}
    private fun confirmDeleteSection(){val sections=db.getSections();if(sections.isEmpty())return;val labels=sections.map{it.name+if(it.id==currentSectionId)" (current)" else ""};AlertDialog.Builder(this).setTitle("Delete Section").setItems(labels.toTypedArray()){_,which->val section=sections[which];AlertDialog.Builder(this).setTitle("Delete "+section.name+"?").setMessage("All students and attendance in this section will be permanently removed.").setPositiveButton("Delete"){_,_->db.deleteSection(section.id);val remaining=db.getSections();if(remaining.isEmpty()){currentSectionId=-1;updateSectionTitle();refresh();showNewSectionDialog(true)}else{currentSectionId=remaining[0].id;updateSectionTitle();refresh()}}.setNegativeButton("Cancel",null).show()}.show()}
    private fun changeDay(delta:Int){cal.add(Calendar.DAY_OF_MONTH,delta);refresh()}
    private fun dateKey()=keyFmt.format(cal.time)
    private fun refresh(){val sections=db.getSections();tvClasses.text=sections.size.toString();renderSections(sections);tvDate.text=SimpleDateFormat("MMMM yyyy",Locale.getDefault()).format(cal.time);if(currentSectionId<=0){tvPresent.text="0";tvAbsent.text="0";tvLate.text="0 late";adapter.setItems(emptyList());emptyState.visibility=View.VISIBLE;fab.visibility=View.VISIBLE;renderCalendar();renderSessions(sections);renderStats(0,0,0,0);return};val students=db.getStudents(currentSectionId,dateKey());adapter.setItems(students);emptyState.visibility=if(students.isEmpty())View.VISIBLE else View.GONE;summaryRow.visibility=View.VISIBLE;fab.visibility=View.VISIBLE;val present=students.count{it.status==1};val late=students.count{it.status==2};val absent=students.count{it.status==3};tvPresent.text=present.toString();tvLate.text="$late late";tvAbsent.text=absent.toString();renderCalendar();renderSessions(sections);renderStats(present,absent,late,students.size-present-absent-late)}
    private fun dp(value:Int)= (value*resources.displayMetrics.density).roundToInt()
    private fun shape(color:Int,radius:Int)=GradientDrawable().apply{setColor(ContextCompat.getColor(this@MainActivity,color));cornerRadius=dp(radius).toFloat()}
    private fun label(value:String,size:Int,bold:Boolean)=TextView(this).apply{text=value;setTextColor(ContextCompat.getColor(this@MainActivity,R.color.canvas_dark));textSize=size.toFloat();if(bold)setTypeface(null,android.graphics.Typeface.BOLD)}
    private fun renderSections(sections:List<Section>){sectionCards.removeAllViews();val colors=intArrayOf(R.color.gold_soft,R.color.mint_soft,R.color.canvas_surface,R.color.white);if(sections.isEmpty())sectionCards.addView(label("No classes yet. Use the menu to create one.",14,false).apply{setTextColor(ContextCompat.getColor(this@MainActivity,R.color.canvas_text_light))});sections.forEachIndexed{index,section->val selected=section.id==currentSectionId;val card=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(18),dp(18),dp(18),dp(18));background=shape(if(selected)R.color.mint_soft else colors[index%colors.size],20)};sectionCards.addView(card,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(10)});val row=LinearLayout(this).apply{gravity=Gravity.CENTER_VERTICAL};card.addView(row);row.addView(label("▦",21,true).apply{gravity=Gravity.CENTER;background=shape(R.color.gold_soft,14)},LinearLayout.LayoutParams(dp(46),dp(46)));val details=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};row.addView(details,LinearLayout.LayoutParams(0,-2,1f).apply{leftMargin=dp(14)});details.addView(label(section.name,17,true));val count=db.getStudents(section.id,dateKey()).size;details.addView(label("$count students · "+if(selected)"Current class" else "Tap to open",13,false).apply{setTextColor(ContextCompat.getColor(this@MainActivity,R.color.canvas_text_light))});row.addView(label(if(selected)"✓" else "›",19,true).apply{gravity=Gravity.CENTER;background=shape(R.color.white,50)},LinearLayout.LayoutParams(dp(34),dp(34)));if(selected)card.addView(label(displayFmt.format(cal.time)+"  ·  $count students",12,true).apply{setPadding(dp(12),dp(7),dp(12),dp(7));background=shape(R.color.white,50)},LinearLayout.LayoutParams(-2,-2).apply{topMargin=dp(14)});card.setOnClickListener{currentSectionId=section.id;updateSectionTitle();refresh()}}}
    private fun renderCalendar(){calendarView.removeAllViews();arrayOf("S","M","T","W","T","F","S").forEach{day->calendarView.addView(label(day,12,true).apply{setTextColor(ContextCompat.getColor(this@MainActivity,R.color.canvas_text_light));gravity=Gravity.CENTER},GridLayout.LayoutParams(GridLayout.spec(0),GridLayout.spec(GridLayout.UNDEFINED,1f)))};val first=(cal.clone() as Calendar).apply{set(Calendar.DAY_OF_MONTH,1)};val offset=first.get(Calendar.DAY_OF_WEEK)-1;val length=first.getActualMaximum(Calendar.DAY_OF_MONTH);for(slot in 0 until offset+length){val day=slot-offset+1;val cell=FrameLayout(this);calendarView.addView(cell,GridLayout.LayoutParams().apply{width=0;height=dp(46);columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f)});if(day<1)continue;val date=(first.clone() as Calendar).apply{set(Calendar.DAY_OF_MONTH,day)};val statuses=if(currentSectionId>0)db.getStudents(currentSectionId,keyFmt.format(date.time)).map{it.status}else emptyList();val absent=statuses.count{it==3};val late=statuses.count{it==2};val present=statuses.count{it==1};val color=if(absent>0&&absent>=present&&absent>=late)R.color.status_absent_fill else if(late>0&&late>=present)R.color.status_late_fill else if(present>0)R.color.status_present_fill else R.color.status_none_fill;val badge=label(day.toString(),13,day==cal.get(Calendar.DAY_OF_MONTH)).apply{gravity=Gravity.CENTER;background=shape(color,50);contentDescription=SimpleDateFormat("MMMM d",Locale.getDefault()).format(date.time)};if(day==cal.get(Calendar.DAY_OF_MONTH))(badge.background as GradientDrawable).setStroke(dp(2),ContextCompat.getColor(this,R.color.canvas_dark));cell.addView(badge,FrameLayout.LayoutParams(dp(36),dp(36),Gravity.CENTER));badge.setOnClickListener{cal.timeInMillis=date.timeInMillis;refresh()}}}
    private fun renderSessions(sections:List<Section>){daySessions.removeAllViews();if(sections.isEmpty()){daySessions.addView(label("No classes scheduled in this account.",13,false));return};sections.forEach{section->val students=db.getStudents(section.id,dateKey());val marked=students.count{it.status>0};daySessions.addView(label((if(marked>0)"✓  " else "○  ")+section.name+"   ·   $marked/"+students.size+" marked",14,section.id==currentSectionId).apply{setPadding(0,dp(7),0,dp(7));setOnClickListener{currentSectionId=section.id;updateSectionTitle();refresh()}})}}
    private fun renderStats(present:Int,absent:Int,late:Int,unmarked:Int){donutChart.setValues(present,absent,late,unmarked);statsLegend.removeAllViews();val values=intArrayOf(present,absent,late,unmarked);val names=arrayOf("Present","Absent","Late","Unmarked");val colors=intArrayOf(R.color.status_present,R.color.status_absent,R.color.status_late,R.color.status_none);val total=values.sum();values.forEachIndexed{i,value->statsLegend.addView(label("● "+names[i]+"  "+(if(total==0)0 else(value*100f/total).roundToInt())+"% ("+value+")",13,true).apply{setTextColor(ContextCompat.getColor(this@MainActivity,colors[i]));setPadding(0,dp(5),0,dp(5))})}}
    override fun onStatusTap(student:Student){val next=when(student.status){0->1;1->3;3->2;else->0};db.setStatus(student.id,dateKey(),next);refresh()}
    override fun onLongPress(student:Student){AlertDialog.Builder(this).setTitle("Remove "+student.name+"?").setMessage("This removes them from this section and deletes their attendance records here.").setPositiveButton("Remove"){_,_->db.removeFromRoster(student.id);refresh()}.setNegativeButton("Cancel",null).show()}
    private fun showEnrollDialog(){if(currentSectionId<=0){showNewSectionDialog(false);return};val available=db.getEnrollableAccounts(currentSectionId);if(available.isEmpty()){AlertDialog.Builder(this).setTitle("No students to enroll").setMessage("All registered student accounts are already enrolled here. Students must be registered before they can be added.").setPositiveButton("OK",null).show();return};val labels=available.map{it.displayName+"  (@"+it.username+")"}.toTypedArray();val checked=BooleanArray(available.size);val dialog=AlertDialog.Builder(this).setTitle("Enroll Students").setMultiChoiceItems(labels,checked){_,which,isChecked->checked[which]=isChecked}.setPositiveButton("Enroll"){_,_->val ids=available.mapIndexedNotNull{i,a->if(checked[i])a.id else null};if(ids.isNotEmpty()){db.enrollAccounts(currentSectionId,ids);refresh()}}.setNegativeButton("Cancel",null).setNeutralButton("Select All",null).create();dialog.show();dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener{val state=!checked.all{it};checked.indices.forEach{checked[it]=state;dialog.listView?.setItemChecked(it,state)};dialog.getButton(AlertDialog.BUTTON_NEUTRAL).text=if(state)"Deselect All" else "Select All"}}
    private fun showDropDialog(){if(currentSectionId<=0){toast("Create or select a section first.");return};val students=db.getStudents(currentSectionId,dateKey());if(students.isEmpty()){AlertDialog.Builder(this).setTitle("No students to drop").setMessage("This section has no enrolled students.").setPositiveButton("OK",null).show();return};val selected=BooleanArray(students.size);AlertDialog.Builder(this).setTitle("Drop Students").setMultiChoiceItems(students.map{it.name}.toTypedArray(),selected){_,i,c->selected[i]=c}.setPositiveButton("Drop selected"){_,_->students.forEachIndexed{i,s->if(selected[i])db.removeFromRoster(s.id);refresh()}}.setNegativeButton("Cancel",null).show()}
    private fun setupFabMenu(){addFabAction("Enroll Students",::showEnrollDialog);addFabAction("Drop Students",::showDropDialog);addFabAction("+ New Section"){showNewSectionDialog(false)};addFabAction("Switch Section",::showSectionPicker);addFabAction("Delete Section",::confirmDeleteSection);addFabAction("Mark All Present"){if(currentSectionId>0){db.markAllPresent(currentSectionId,dateKey());refresh()}};addFabAction("Logout"){AuthSession.logOut(this)}}
    private fun addFabAction(title:String,action:()->Unit){fabMenu.addView(label(title,14,true).apply{setTextColor(ContextCompat.getColor(this@MainActivity,R.color.brand_green));gravity=Gravity.CENTER;setPadding(dp(18),dp(10),dp(18),dp(10));background=shape(R.color.white,50);elevation=dp(3).toFloat();setOnClickListener{toggleFab();action()}},LinearLayout.LayoutParams(-2,dp(44)).apply{bottomMargin=dp(8)})}
    private fun toggleFab(){fabOpen=!fabOpen;fab.animate().rotation(if(fabOpen)45f else 0f).setDuration(220).start();if(fabOpen){fabScrim.alpha=0f;fabScrim.visibility=View.VISIBLE;fabScrim.animate().alpha(1f).setDuration(220).start();fabMenu.visibility=View.VISIBLE;for(i in 0 until fabMenu.childCount){val row=fabMenu.getChildAt(i);row.alpha=0f;row.translationY=dp(24).toFloat();row.animate().alpha(1f).translationY(0f).setStartDelay(i*35L).setDuration(220).start()}}else{fabScrim.animate().alpha(0f).setDuration(180).withEndAction{fabScrim.visibility=View.GONE}.start();fabMenu.animate().alpha(0f).translationY(dp(20).toFloat()).setDuration(180).withEndAction{fabMenu.visibility=View.GONE;fabMenu.alpha=1f;fabMenu.translationY=0f}.start()}}
    override fun onCreateOptionsMenu(menu:Menu)=false
    override fun onOptionsItemSelected(item:MenuItem):Boolean=when(item.itemId){R.id.action_new_section->{showNewSectionDialog(false);true};R.id.action_switch_section->{showSectionPicker();true};R.id.action_delete_section->{confirmDeleteSection();true};R.id.action_enroll->{showEnrollDialog();true};R.id.action_mark_all->{db.markAllPresent(currentSectionId,dateKey());refresh();true};R.id.action_logout->{AuthSession.logOut(this);true};else->super.onOptionsItemSelected(item)}
    private fun toast(message:String){Toast.makeText(this,message,Toast.LENGTH_SHORT).show()}
    override fun onDestroy(){if(::db.isInitialized)db.close();super.onDestroy()}
}
