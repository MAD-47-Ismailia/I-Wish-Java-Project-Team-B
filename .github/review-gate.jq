# Input: the reviews of a pull request, oldest first. Args: $author, $head (latest commit).
# A reviewer's latest decision counts. Comments don't change it.
[ .[] | select(.user.login != $author and (.state | IN("APPROVED", "CHANGES_REQUESTED", "DISMISSED"))) ]
| group_by(.user.login) | map(last)
| if any(.state == "CHANGES_REQUESTED") then "failure Changes requested"
  elif any(.state == "APPROVED" and .commit_id == $head) then "success Approved by a teammate"
  else "pending Waiting for a teammate to approve the latest commit"
  end
