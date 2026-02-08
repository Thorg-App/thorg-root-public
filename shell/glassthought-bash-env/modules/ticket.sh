# https://github.com/wedow/ticket/tree/master
#
# Use this as part of generation of claude md files so that ticketing tool is loaded right away into the context rather than have claude wait to use [tk help]
ticket_help_for_claude_md(){
  echo "This project uses a CLI ticket system=[tk] for task management."
  echo "USE tk to manage tasks outside of your current session."
  echo "USE tk to create new ticket for follow up items."
  echo "USE tk to close tickets for completed tasks."

  echo "<tk help>"
  ei2 tk help
  echo "</tk help>"
}
export -f ticket_help_for_claude_md