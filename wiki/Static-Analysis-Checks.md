## Table of Contents

- [Background](#background)
- [Static analysis checks in Oppia Android](#static-analysis-checks-in-oppia-android)
  - [RegexPatternValidation Check](#regexpatternvalidation-check)
    - [Generic regex pattern matching against file names](#generic-regex-pattern-matching-against-file-names)
    - [Generic regex pattern matching against file contents](#generic-regex-pattern-matching-against-file-contents)
    - [XML syntax check](#xml-syntax-check)
    - [Test file presence check](#test-file-presence-check)
    - [Accessibility label check](#accessibility-label-check)
    - [KDoc validity check](#kdoc-validity-check)
    - [TODO open checks](#todo-open-checks)
    - [TODO issue resolved check](#todo-issue-resolved-check)
    - [TODO closing issues check](#todo-closing-issues-check)
    - [How to run static checks locally](#how-to-run-static-checks-locally)
    - [Developer Video - Understanding CI check failures](#developer-video---understanding-ci-check-failures)

# Background
Static analysis is a method of debugging by examining source code before a program is run. It’s done by analyzing a set of code against a set (or multiple sets) of coding rules.

The primary benefit is that it increases our ability to reliably enforce best practices. This is because humans make mistakes. Humans can unknowingly miss some places while reviewing, but with static analysis, this scenario will never happen.

It takes time for developers to do manual code reviews. Automated tools are much faster.
Static code checking helps to detect problems early on by pinpointing exactly where the error is in the code before a reviewer even looks at it.

<br />

<p align="center">
<img width="800" align="top" alt="Development flow without static analysis figure" src="https://user-images.githubusercontent.com/55937724/129643738-0ac235fc-32ae-4f92-8265-3024d97b597c.png" />

<br /><div align="center"><em>Development flow without static analysis</em></div>
</p>

<br /><br /><br />

<p align="center">
<img width="800" align="top" alt="Development flow with static analysis figure" src="https://user-images.githubusercontent.com/55937724/129644475-73d75380-8cd2-45a6-a4ea-9e4c3484cd82.png" />

<br /><div align="center"><em>Development flow with static analysis</em></div>
</p>

<br />

We can see how a static analysis tool (in this case a linter) simplified the flow and saved the time of both the developer and the reviewer which was wasted earlier in correcting the lint errors.

This page outlines the static analysis checks implemented in Oppia Android, instructions for how to utilize & maintain them, and instructions for introducing new checks to help enforce best practices as the codebase continues to scale.

# Static analysis checks in Oppia Android

## RegexPatternValidation Check

### Generic regex pattern matching against file names
This check ensures that there are no prohibited file path patterns present in the repository.

#### Purpose & adding new patterns
This check is needed so as to prevent a particular type of file from being added into a wrong directory.

For example: If we want to prevent activities from being added into the any directory except testing and app, then we have to add its regex pattern in the [scripts/assets/filename_pattern_validation_checks.textproto](https://github.com/oppia/oppia-android/blob/2da95a53928bc989f5959fbac211f7f7ca0a753f/scripts/assets/filename_pattern_validation_checks.textproto) file like this:

```textproto
filename_checks {
  prohibited_filename_regex: "^((?!(app|testing)).)+/src/main/.+?Activity.kt"
  failure_message: "Activities cannot be placed outside the top-level app or testing directories."
}
```

#### Fixing failures
In general, failures for this check should be fixed by moving the file to the correct directory. In cases where that can’t happen or the check is wrong, please:

1. Add the file as an exemption in [scripts/assets/filename_pattern_validation_checks.textproto](https://github.com/oppia/oppia-android/blob/2da95a53928bc989f5959fbac211f7f7ca0a753f/scripts/assets/filename_pattern_validation_checks.textproto) for the corresponding failing check in <textproto_file_path>, e.g.:
```textproto
filename_checks {
  prohibited_filename_regex: "^((?!(app|testing)).)+/src/main/.+?Activity.kt"
  failure_message: "Activities cannot be placed outside the top-level app or testing directories."
  exempted_file_name: "testing/src/main/SampleActivity.kt"
}
```
2. Add an explanation to your PR description detailing why this exemption is correct

### Generic regex pattern matching against file contents
This check ensures that there are no prohibited file contents present in the repository.

#### Purpose & adding new patterns
This check is needed so as to prevent the use of any prohibited content in a file which allows the team to introduce specific best practices checks.

For example: If we want to prevent the use of support library in the repository, then we have to add its regex pattern in the [scripts/assets/file_content_validation_checks.textproto](https://github.com/oppia/oppia-android/blob/2da95a53928bc989f5959fbac211f7f7ca0a753f/scripts/assets/file_content_validation_checks.textproto) file like this:

```textproto
file_content_checks {
  filename_regex: ".+?.kt"
  prohibited_content_regex: "^import .+?support.+?$"
  failure_message: "AndroidX should be used instead of the support library"
}
```

#### Fixing failures
In general, failures for this check should be fixed by not using the prohibited content in the repository (the error message of the failure should explain what should be used, instead).

In cases where that can’t happen or the check is wrong, please:

1. Add the file as an exemption in [scripts/assets/file_content_validation_checks.textproto](https://github.com/oppia/oppia-android/blob/2da95a53928bc989f5959fbac211f7f7ca0a753f/scripts/assets/file_content_validation_checks.textproto) for the particular check which is failing.
For example: a file which has relative path to root as app/src/main/java/org/oppia/android/home/SampleActivity.kt, should be added as follows to the corresponding failing check:
   ```textproto
   file_content_checks {
     filename_regex: ".+?.kt"
     prohibited_content_regex: "^import .+?support.+?$"
     failure_message: "AndroidX should be used instead of the support library"
     exempted_file_name: "app/src/main/java/org/oppia/android/home/SampleActivity.kt"
   }
   ```
2. Add an explanation to your PR description detailing why this exemption is correct

## XML syntax check
This check ensures that all the XML files present in the repository are syntactically correct.

### Purpose
There are no linters to evaluate XML correctness. This check performs a fast check of correctness before any attempts to build the app will complete, allowing for a faster feedback cycle for potential XML issues.

### Fixing failures
To fix failures for this check: correct the syntax of the XML file which is failing the check.

## Test file presence check
This check ensures that all the production (file which is not a test file) Kotlin files must have a corresponding test file present.

### Purpose
To ensure that we are not missing tests for any production file being added to the codebase, this check is needed. It helps us to ensure production files have corresponding tests and reminds the contributor to add tests for new code added.

### Fixing failures
In general, failures for this check should be fixed by: adding a corresponding test file which has tests for the file which fails this check.

Important things to note:
- The file name of the added test file must be file_name without extension + “Test.kt”. For example: For a file named as “SampleFragment.kt” failing this check, the name of the added test file should be “SampleFragmentTest.kt”.
- The relative paths must match for the "production" file (i.e. the file being tested) and its test. For example, if "SampleFragment.kt" above is under app/src/main/java/org/oppia/android/app/sample then its test needs to be under app/src/test/java/org/oppia/android/app/sample. Note that the exact test directory layout depends on the corresponding top-level directory/layer (e.g. scripts places its tests under a javatests/ directory, instead).

In cases where a test can’t be added, or the check is wrong, please:

1. Add it as an exemption by providing its relative path to root in [script/assets/test_file_exemptions.textproto](https://github.com/oppia/oppia-android/blob/2da95a53928bc989f5959fbac211f7f7ca0a753f/scripts/assets/test_file_exemptions.textproto).
Also, note that the file paths in the textproto file are maintained in lexicographical order. While adding any new file, please add it only at the correct lexicographical position, so that the list remains sorted. For example if we want to add the 'ActivityComponent.kt' file to the exemption list, at the correct lexicographical position in the textproto file add:
   ```textproto
   exempted_file_path: "app/src/main/java/org/oppia/android/app/activity/ActivityComponent.kt"
   ```
2. Add an explanation to your PR description detailing why this exemption is correct.

Following are the cases where its valid to have test file exemptions:
1. Interface files.
2. Files with only constants defined (no logic).
3. Cases when tests fail to pass code coverage.
4. Cases when a test is verifying additional functionality beyond what can be tested in its usual test suite (for these cases use the 'is_extra_test' property in the exemption structure). See the following example:
   ```textproto
   test_file_exemption {
     exempted_file_path: "utility/src/test/java/org/oppia/android/util/math/NumericExpressionParserTest.kt",
     is_extra_test_file: true
   }
   ```
   In this example, `NumericExpressionParserTest` is an extra test. It doesn't correspond to a production file (i.e. there's no `NumericExpressionParser`). Instead, it's actually testing `MathExpressionParser` with a specific set of numeric expressions to verify the parser's behavior for those cases. There are a number of such 'extra' tests throughout the codebase to either help split up very large test suites (like this case), or to test something highly specific such as integration pathways (example: `PlatformParameterIntegrationTest`).

## Accessibility label check
This check ensures that activities are defined with accessibility labels.

### Purpose
For users requiring accessibility assistance (e.g. using a screen reader), activity labels are very important since they are read by screen readers to provide context on where the user is within the app. Suppose, on the button click, the app transits to a new activity. An unassisted user will likely face no barriers in understanding that a new screen/activity has opened, but accessibility users need an indication so that they can be notified that the transition to a new activity has been successfully made. For this reason, all activities must be defined with accessibility labels.

### Fixing failures
If it’s a production activity, add a label.

If it’s a test activity or an activity that can’t/shouldn’t have a label, add an exemption by providing its relative path to root in [script/assets/accessibility_label_exemptions.textproto](https://github.com/oppia/oppia-android/blob/2da95a53928bc989f5959fbac211f7f7ca0a753f/scripts/assets/accessibility_label_exemptions.textproto). If an exemption is added, please include a rationale in your PR description explaining why this exemption is correct.
Also, note that the exemptions in the textproto file are maintained in lexicographical order. While adding any new Activity, please add it only at the correct lexicographical position, so that the list remains sorted.

For example if we want to add the 'RecentlyPlayedActivity' to the exemption list, add:
```
exempted_activity: "app/src/main/java/org/oppia/android/app/home/HomeActivity"
```
at the correct lexicographical position in the textproto file.

## KDoc validity check
This check ensures that all non-private declarations/members are documented with KDocs.

### Purpose
To ensure that we are not missing the documentation for any non-private decorations or members, this check is needed. Documentation is very important as it helps team members understand specific contexts within the codebase. Therefore, we should document as much as we can. Further, to ensure consistency we generally expect that all non-private members within Kotlin files are documented (per our [style guide](https://developer.android.com/kotlin/style-guide#usage)).

### Fixing failures
To fix failures for this check is to add a KDoc at the member which is missing it. Please refer to the failure logs to get the exact location (file path and line number) of the failure. For guidance on how to write KDocs, please look at our [style guide](https://developer.android.com/kotlin/style-guide).

## TODO open checks
This check ensures that every TODO present in the codebase corresponds to open issues on GitHub and is also correctly formatted as per the convention.

### Purpose
To avoid scenarios where a TODO was added not corresponding to an open issue on GitHub, this check is particularly needed. Having a corresponding issue for a TODO helps us to track its progress. Also, in order to maintain consistency we want all the TODOs to be formatted as per the convention.

### Running the command
The TODO open check can be run as follows:
```sh
bazel run //scripts:todo_open_check -- $(pwd) scripts/assets/todo_open_exemptions.pb
```

Please note, however, that this tool requires the GitHub CLI to be set up and _logged in_ on your local machine. Specifically, you'll need to:
- Follow the instructions on the GitHub CLI repository page to install the tool: https://github.com/cli/cli?tab=readme-ov-file#installation.
- Follow the instructions on the tool's official documentation to authenticate (e.g. via ``gh auth login``): https://cli.github.com/manual/gh_auth_login.

Some things to note:
- If you're using a headless environment, you can force the browser check to fail by setting the ``GH_BROWSER`` variable to a non-existent command ahead of ``gh auth login``. This allows you to authenticate on a different machine.
- You don't need to authenticate using a browser. This defaults to creating a PAT (personal access token) with full access to your account. While that can be helpful, it may not be what you want (in which case you can create a fine-grained PAT for authenticating the tool). The minimum required scopes for the token are mentioned in the command's output while authenticating the tool.

If you decide to use a personal access token, you can generate a fine-grained one via the Developer settings section of your GitHub profile. It only needs access to public repositories and no other permissions for the purpose of Oppia's scripts.

### Fixing failures

#### TODO formatting failure
To fix the formatting failure, please make sure that the added TODO is strictly as per this format (please pay attention to the whitespaces):

Kotlin & Java files:
```
// TODO(#ISSUE_NUMBER): <todo_description>
```
Shell & BUILD/Bazel files:
```
# TODO(#ISSUE_NUMBER): <todo_description>
```
XML files:
```
<!-- TODO(#ISSUE_NUMBER): <todo_description> -->
```
#### TODO Open issue failure
To fix this failure: there are 3 ways:
1. Repurpose the TODO to a new issue.
2. If the TODO has been resolved then please remove it from the repository.
3. Reopen the issue.

#### Case when using ‘TODO’ keyword for documentation purposes
If it’s a case where a ‘TODO’ keyword has been used for documentation purposes or if it's not meant to correspond to a future work, then please add an exemption for it. Add a new TODO exemption in the [scripts/assets/todo_open_exemptions.textproto](https://github.com/oppia/oppia-android/blob/2da95a53928bc989f5959fbac211f7f7ca0a753f/scripts/assets/todo_open_exemptions.textproto).
Example:
```textproto
todo_open_exemption {
  exempted_file_path: <relative_path_to_file>,
  line_number: <line_number_where_the_todo_is_present>
}
```

Alternatively, the textproto can be entirely generated by passing ``regenerate`` to the command as so:

```sh
bazel run //scripts:todo_open_check -- $(pwd) scripts/assets/todo_open_exemptions.pb regenerate
```

## TODO issue resolved check
The check ensures that a TODO issue is not closed until all of its corresponding TODO items are resolved.

### Purpose
We need this check to avoid scenarios like missing a TODO item not being resolved and its issue being mistakenly closed, since this should result in confusing contexts where a team member looking up a particular TODO from code sees that the issue is closed and isn’t sure whether the issue has actually been resolved. If a TODO issue is closed without resolving all of its TODO items, then it will be reopened automatically by the GitHub actions bot with a comment containing the unresolved TODOs.

### Fixing failures
To fix the failures for this check: resolve the TODO items and then close the issue. If the TODO items are not resolved the issue will remain in the open state.

## TODO closing issues check
This check ensures that a PR doesn't close an issue that still has TODOs in the codebase.

### Purpose
If an issue is closed while it still has TODOs, the [TODO issue resolved check](#todo-issue-resolved-check) reopens it. That only happens after the PR is merged, so the PR ends up on `develop` saying it fixes the issue even though the issue stays open. This check catches the problem while the PR is still open.

### Running the command
The check can be run locally as follows:
```sh
bazel run //scripts:todo_closing_issues_check -- $(pwd)
```

The branch needs to be pushed to your fork first. The check looks for an open PR from the remote branch that the current branch tracks, then from the branch with the same name on your fork (the `origin` remote). If neither has one, the check is skipped. Like the [TODO open checks](#todo-open-checks), it needs the GitHub CLI to be installed and logged in.

In CI, the check is given the git ref being checked (e.g. ``refs/pull/123/merge``) and the repository owner instead, and in the merge queue it takes the PR number from the merge queue branch name.

### Fixing failures
The failure lists the TODOs for each issue that the PR will close. To fix this failure, either:
1. Resolve those TODOs in the PR.
2. If the PR only fixes part of the issue, use ``Fixes part of #ISSUE_NUMBER`` in the PR description instead of ``Fixes #ISSUE_NUMBER``.

## Java lint check
// TODO([#3690](https://github.com/oppia/oppia-android/issues/3690)): Complete static checks Wiki

## Kotlin lint check
// TODO([#3690](https://github.com/oppia/oppia-android/issues/3690)): Complete static checks Wiki

## Protobuf lint check
// TODO([#3690](https://github.com/oppia/oppia-android/issues/3690)): Complete static checks Wiki

## Bazel lint check
// TODO([#3690](https://github.com/oppia/oppia-android/issues/3690)): Complete static checks Wiki

# How to add a new Static analysis check
// TODO([#3690](https://github.com/oppia/oppia-android/issues/3690)): Complete static checks Wiki

# How to run static checks locally
There are two ways to run static checks locally. You can either run all checks locally with the command `bash scripts/static_checks.sh` or run individual commands based on the name of the failing check on GitHub CI.

Running `bash scripts/static_checks.sh` should take around 10 minutes for a clean run (after running `bazel clean`) and around 2-5 minutes for subsequent runs.

To fix failing tests from GitHub CI individually, follow the steps below.
- Go to the failing CI check in your GitHub PR.
- Scroll to the top of the failing CI check logs, and find the Bazel command that was run for this script.
- Alternatively, in Android Studio, go to the `.github` folder and find the [static_checks.yml](https://github.com/oppia/oppia-android/blob/develop/.github/workflows/static_checks.yml) file. Search for the line that corresponds to the name of the job that failed. You can then run the same script on your local terminal.
- You can also go to scripts/static_checks.sh to view the failing check and run it locally.

Note: Before running the script command in your local terminal, make sure you have Bazel installed. To learn how to set up Bazel for Oppia Android, follow these [instructions](https://github.com/oppia/oppia-android/wiki/Installing-Oppia-Android#install-bazel). Also, make sure you have `oppia-android-tools` installed since static checks rely on these tools to be able to perform some of the checks. To install oppia-android-tools, run `bash scripts/setup.sh` in the oppia-android directory.

### Developer Video - Understanding CI check failures
Learn how to interpret and troubleshoot oppia-android CI check failures in this insightful [developer video](https://youtu.be/HLzHQULZbJE?si=RLY9_8Yzv5cjYM7q).
