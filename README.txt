track_yo_time is a time keeping app integrated with local MariaDB database.
The purpose of this project is to keep track of how much time you've spent working on a specific task for a project within a company for the purpose of accurate billing. Another function of this app is to remind the user to take a break depending on the set time that user chooses. It will have a small UI with a voice message to remind the user to take a break every X minutes, track the time user spent working on a task/project - break time taken and calculate the total time spent.

What been done:
- MariaDB database has been created with the following table.
	company
	project
	task
- Main classes that will be used have been created.
	Company
	Project extends Company
	TimeClass
	Task extends TimeClass
	Database Connection helper class
		Database User created with CRUD privileges
	GUI started

What still needs to be done:
- No database logic has been implemented (query)
- No calculation logic has been implemented
- GUI needs to be completed
- Audio file needs to be obtained/implemented
- Core logic and testing still needs to be done.
