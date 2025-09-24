import com.cloudbees.plugins.credentials.*
import com.cloudbees.plugins.credentials.domains.*
import jenkins.model.*
import hudson.model.*

class CredentialsDelete {
    /**
     * Deletes a credential by ID from the specified domain and store.
     * @param credentialsId The ID of the credential to delete.
     * @param domainName The domain name (use '_' for global domain).
     * @param storeContext The context (Jenkins.instance for global, or a Folder).
     * @return true if deleted, false otherwise.
     */
    static boolean deleteCredential(String credentialsId, String domainName = '_', Object storeContext = Jenkins.instance) {
        def store = CredentialsProvider.lookupStores(storeContext).find { it.provider.class.displayName.contains('System') }
        if (!store) {
            println "No credentials store found for context: ${storeContext}"
            return false
        }
        def domain = store.getDomainByName(domainName) ?: Domain.global()
        def creds = store.getCredentials(domain)
        def credToDelete = creds.find { it.id == credentialsId }
        if (credToDelete) {
            store.removeCredentials(domain, credToDelete)
            println "Deleted credential '${credentialsId}' from domain '${domainName}'"
            return true
        } else {
            println "Credential '${credentialsId}' not found in domain '${domainName}'"
            return false
        }
    }
}