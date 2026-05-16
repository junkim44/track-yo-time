# track-yo-time
Java project to create a small widget/windows form timer that tracks your hours of work and records based on the company and project/task into a local postgres db.

Functions
- Connection to local database java program will read and write with CRUD privileges
- basic time function to keep track of time
- reminder to take a break at the interval that user decides.
  - Example: every hour, remind me to take a break with a preset audio message.
  - Have a button for break that user can push to stop the timer.
- User can set how much break time they get
  - Example: every hour, I want to take 15 minute breaks
  - After 15 minutes, the program will alert the user via preset audio message
- Ability to view the time logs on the app
  - Click a button to show bigger form with all of the logs that can be categorized by company and project.
- At the start of the work session, user can select company and project, if they want, have a nullable textbox option to put what task they're working on, to get further itemization.
- Have a function where if the user did not close the app properly, the last state gets saved into db or pop up on the next time the user opens the app
- 
