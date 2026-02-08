# Cloudflare tunnel configuration for Windows Jenkins

$script:TUNNEL_NAME = "jenkins-windows"
$script:JENKINS_HOSTNAME = "jenkins-windows.thorg.app"
$script:JENKINS_PORT = 8080
$script:CLOUDFLARED_DIR = "$env:USERPROFILE\.cloudflared"
$script:CONFIG_FILE = "$script:CLOUDFLARED_DIR\config.yml"
$script:SYSTEM_CLOUDFLARED_DIR = "C:\Windows\System32\config\systemprofile\.cloudflared"
