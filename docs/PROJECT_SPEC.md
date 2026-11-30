# i-Wish — Project Specification (from instructors)

This is a transcription of `docs/reference/i-Wish_Project_Specifications.pdf`. The PDF is the source of truth if the two ever differ.

## Abstract
i-Wish is a desktop application where the user adds friends, creates his wish list, checks his friends' wish lists, and makes his friends happy by contributing to buy them items from their wish lists.

## Client requirements
1. Register / Sign-in
2. Add / Remove friends
3. Accept / Decline friend request
4. Create, update, delete my wish list
5. View my friends list
6. View my friends' wish lists
7. Contribute to buying one or more items from a friend's wish list with a specific amount of money toward its price
8. Chat with friends (1-to-1), and join a **secret gift coordination chat** with friends about a specific wish item (hidden from the wish-list owner). Chats must be saved (files may be a good option).
9. **[As buyer]** Receive a notification when a gift item's price is fully collected
10. **[As receiver]** Receive a notification that an item on the wish list has been bought by specific friend(s). It **must include a short video**.
11. Friendly GUI ("please make the user happy and let him enjoy the app")

## Server requirements
1. Start / Stop
2. Manipulate the database:
   - Connection
   - Queries
   - Adding the items users build their wish lists from (via admin, database insertion, Amazon web service, any RESTful web service, or web crawling (**bonus**))
3. Handle client connections
4. Handle client requests
5. Handle gift completion

## Support tools
- Wireframes: Balsamiq, Adobe XD, or Figma
- Agile: Trello

## Milestone 1 — Monday, 7 December 2026
- GitHub project
- Database schema and implementation
- GUI design v1.0
- Draft plan / description of how we'll implement it (UML if possible)
- Task assignment to team members shown on Trello

## Final delivery — 15 December 2026
Package:
1. GitHub repository link
2. Executable JAR files
3. i-Wish NetBeans project
4. README describing how to run and use the project, plus the team members' names

The group leader emails the delivery to hshamdy@iti.gov.eg, mhhussien@iti.gov.eg, sfahim@iti.gov.eg, yahosny@iti.gov.eg, with teammates in CC.

## Defense & evaluation
- Held in person at ITI: a live demo on **4–5 machines, 3–4 clients plus a server, over a network**.
- Each member must prove participation in **client logic, server logic, UI, and database handling**. This is measured by **number of GitHub pushes** and **completed Trello tasks**.
- Grading depends on each person's share of effective participation.
