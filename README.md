# Networking
## Networking By Arjun Bawa CS 193 Project.
Networking is a Java Desktop application that connects Students with industry professionals for a 30 min in person coffee chat using Googles Places API to locate the most convenient shop for both parties.

## THE PROBLEM:
The main problem was that it is incredibly hard to have a genuine meeting with someone unless you have some for of pre existing connection with a professional. It becomes unfair and skewed in who you can meet.
Networking fixes this because it allows Professionals to share their available time and students to find a interesting professional to meet with. 

## HOW ITR WORKS:
The desktop interface is made using Java Swing. each client sends a http request to a java http server. the server is able to understand the difrent actions of acount, availibiulty, meeting actions and stores the data in a simple SQLite database. Only the server accesses the database. 

### System Diagram
![Networking System Diagram](docs/Networking-flowchart.drawio.png)

## TECH STACK:
Java - language to develop 
JAVA Swing - User display
Java HTtpServer - HTTP server
Java HttpClient - connects a client to the HTTP server
Gson - processing JSON
SQLite  - data storage, database storing all info 
Maven - ensures build 
Google Geoccoding API - gets user location (Neighborhood box)
Google Places API - New api, genuinely saved hte project -> provides real locations of the coffeeshops as well as the rating. 

## INSTALING GUIDE:
You will need to have java 17 or later to run this
Obviously github
My Google API key (please dont test like crazy im on the free API key)

Step 1: Clone the repo, you can run this comand to clone it:

git clone https://github.com/greenjaguar/Networking.git
cd Networking

Step 2: Config Google Maps, run this comand:

mkdir -p config
nano config/server.properties

Step 3: add my api key and exit

GOOGLE_MAPS_API_KEY=AIzaSyDT-DKUQMn70IoGwI6qj01grx9c5qajkEc

Step 4: run the code: (this compliles the code, starts up the code, and opens 2 clients so you can test both the student and professional at the same time. You might need to move one window to see the second)

./run.sh two

## EXAMPLE INPUTS:
For the sake of example ill provide a made up student and professional, once they are made you can login using the password.

Student: 
Username: JohnPurdue
Real name: John Purdue
Password: 123456
(SignUp)
School: Purude
Major: CS
Career: Tech
City: Lafayette, IN
Neighborhood: Purdue Campus
Travel : 5 miles

Professional: 
Username: KingJames
Real name: LeBron James
Password: 123456
(SignUp)
Job Title: SWE
Compnay: Meta
Industry: Tech
Education: Purdue CS
Bio: I am lebron
Linkden: (you can skip)
City: Lafayette, IN
Neighborhood: Daily
Travel: 10 miles

Then as a profesional you can create a meeting slot, do so and switch to the student and click request, now in the meetings tab you should see a pending. As a Professional check the Meeting tab and confirm. You can them chose a cafe from the 3 that will be recomended, you must agree on a shop with both clients for the meeting to change from pending to confirmed. 

END SAMPLE TEST

You can also test these things:
Two students request the same slot, the first one to request will go through
Professionals declining meetings
Professionals toggling the availibel now button

## Roadmap:
Planning and Design::
- [x] Identify the problem and target users
- [x] Create the Eisenhower Matrix
- [x] Design the client server architecture
- [x] Create the system flowchart
- [x] Plan the student and professional interfaces

MVP Development:
- [x] Build the Java Swing interface
- [x] Create student and professional registration
- [x] Add editable user profiles
- [x] Connect clients to the Java HTTP server
- [x] Set up SQLite data storage
- [x] Implement professional search
- [x] Add professional availability slots
- [x] Implement Available Now
- [x] Create meeting requests and responses
- [x] Prevent double booking
- [x] Connect Google Geocoding and Places APIs
- [x] Implement coffee shop ranking
- [x] Require approval from both participants
- [x] Support manual coffee shop suggestions
- [x] Create the Bash launcher for running multiple clients

Future Improvemeents:
- [ ] Calendar integration
- [ ] Meeting reminders
- [ ] Additional professional search filters

## My video demo link: 
https://drive.google.com/drive/folders/1kJNFKaIAdZ0W_mu26J6yDQShI4CjBblw?usp=sharing
https://drive.google.com/file/d/1k53mJBIb8XvSM0JLNTMvggauW4ZLhUj0/view?usp=sharing



