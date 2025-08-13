
# Getting Jira active sprint via Jenkins
Call Jira’s REST API to get the active sprint name. Call Jenkins’ REST API to trigger a job with that sprint name as a parameter.

## Store in GitHub Secrets
Go to your repo → Settings → Secrets and variables → Actions → New repository secret
Add your credentials to Jenkins
Two secure options:

### Option A – Jenkins Credentials Manager
Go to Manage Jenkins → Credentials → System → Global credentials.


### Option B - Git Secret
Go to your repo → Settings → Secrets and variables → Actions → New repository secret
Add your credentials to Jenkins
Two secure options:

Add:
```
JIRA_DOMAIN = https://yourcompany.atlassian.net
JIRA_EMAIL = your.email@company.com
JIRA_TOKEN = your_jira_api_token
JENKINS_URL = https://jenkins.company.com
JENKINS_USER = jenkins_user
JENKINS_TOKEN = your_jenkins_api_token
```

