import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Duration;

public class TimeClass {
    // Attributes
    private LocalDate startDate;
    private LocalDate endDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private Duration elapsedTime;

    // encapsulation getters and setters
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate newStartDate){ this.startDate = newStartDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate newEndDate) { this.endDate = newEndDate; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime newStartTime) { this.startTime = newStartTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime newEndTime) { this.endTime = newEndTime; }
    public Duration getElapsedTime() { return elapsedTime; }
    public void setElapsedTime(Duration newElapsedTime) {
        this.elapsedTime = newElapsedTime;
    }

    // empty constructor for initializing
    public TimeClass(){}

    // constructor
    public TimeClass(LocalDate sDate, LocalDate eDate, LocalTime sTime, LocalTime eTime, Duration elapsed){
        this.startDate = sDate;
        this.endDate = eDate;
        this.startTime = sTime;
        this.endTime = eTime;
        this.elapsedTime = elapsed;
    }
    // method for starting the timer
    public void startTimeNow(){
        // set startDate
        setStartDate(LocalDate.now());
        // set startTime
        setStartTime(LocalTime.now());
        // show message
        System.out.println("Timer started " + getStartDate() + " " + getStartTime());
    }
    // method for end time
    public void endTimeNow(){
        // set endDate
        setEndDate(LocalDate.now());
        // set endTime
        setEndTime(LocalTime.now());
        // get show the end time and duration.
        System.out.println("Timer ended " + getEndDate() + " " + getEndTime());
        System.out.println("Duration: " + getElapsedTime());
    }

}
