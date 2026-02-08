// Enable Jenkins security for Windows
// Uses pre-generated admin-password.txt (created by 1-Install-Jenkins.ps1)
import jenkins.model.*
import hudson.security.*
import jenkins.install.InstallState

def instance = Jenkins.getInstance()

// Skip the setup wizard
instance.setInstallState(InstallState.INITIAL_SETUP_COMPLETED)

// Read admin password from file (generated during installation)
def jenkinsHome = System.getenv("JENKINS_HOME") ?: "C:\\Jenkins"
def passwordFile = new File(jenkinsHome, "secrets/admin-password.txt")

if (!passwordFile.exists()) {
    throw new RuntimeException("Password file not found: ${passwordFile.absolutePath}. Run 1-Install-Jenkins.ps1 first.")
}

def password = passwordFile.text.trim()
println "Using admin password from: ${passwordFile.absolutePath}"

// Set up security realm with admin user
def hudsonRealm = new HudsonPrivateSecurityRealm(false)
hudsonRealm.createAccount("admin", password)
instance.setSecurityRealm(hudsonRealm)

// Allow logged in users to do anything
def strategy = new FullControlOnceLoggedInAuthorizationStrategy()
strategy.setAllowAnonymousRead(false)
instance.setAuthorizationStrategy(strategy)

// Disable CSRF for REST API (already done via Java flag, but ensure it)
instance.setCrumbIssuer(null)

instance.save()

println "Jenkins security enabled. Username: admin"
