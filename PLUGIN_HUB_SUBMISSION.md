# Plugin Hub Submission Guide

Follow these steps to submit your plugin to the RuneLite Plugin Hub.

## Prerequisites

- GitHub account
- Git installed locally

## Step 1: Create GitHub Repository

1. Go to https://github.com/new
2. Repository name: `gim-visualiser-plugin`
3. Make it **Public** (required for Plugin Hub)
4. Do NOT initialize with README (we already have one)
5. Click "Create repository"

## Step 2: Push Plugin to GitHub

Open a terminal in `d:\NON EDU\GIM\gim-visualiser-plugin` and run:

```bash
git init
git add .
git commit -m "Initial commit: GIM Visualiser plugin"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/gim-visualiser-plugin.git
git push -u origin main
```

Replace `YOUR_USERNAME` with your GitHub username.

## Step 3: Update Support URL

Edit `runelite-plugin.properties` and replace `YOUR_USERNAME` with your actual GitHub username in the support URL.

Then commit and push:
```bash
git add runelite-plugin.properties
git commit -m "Update support URL"
git push
```

## Step 4: Get Your Commit Hash

Run this command and copy the full commit hash:
```bash
git rev-parse HEAD
```

## Step 5: Fork Plugin Hub Repository

1. Go to https://github.com/runelite/plugin-hub
2. Click "Fork" in the top right
3. This creates your own copy at `https://github.com/YOUR_USERNAME/plugin-hub`

## Step 6: Add Plugin Manifest

1. Clone your forked plugin-hub:
   ```bash
   git clone https://github.com/YOUR_USERNAME/plugin-hub.git
   cd plugin-hub/plugins
   ```

2. Create a new file named `gim-visualiser` (no extension) with this content:
   ```
   repository=https://github.com/YOUR_USERNAME/gim-visualiser-plugin.git
   commit=PASTE_YOUR_COMMIT_HASH_HERE
   ```

3. Commit and push:
   ```bash
   git add plugins/gim-visualiser
   git commit -m "Add GIM Visualiser plugin"
   git push
   ```

## Step 7: Submit Pull Request

1. Go to your forked plugin-hub on GitHub
2. Click "Contribute" > "Open pull request"
3. Title: "Add GIM Visualiser plugin"
4. Description: Brief description of what the plugin does
5. Submit the PR

## Step 8: Wait for Review

The RuneLite team will review your plugin. They may:
- Request code changes
- Ask questions about functionality
- Approve and merge

Once merged, your plugin will appear in the Plugin Hub within a few hours.

## Important Notes

- The plugin must not violate OSRS or RuneLite rules
- No automation, botting, or rule-breaking features
- Keep dependencies minimal
- Follow RuneLite coding conventions

## Updating Your Plugin

After your plugin is on the Plugin Hub, to push updates:

1. Make changes to your plugin repo
2. Commit and push to GitHub
3. Get the new commit hash
4. Update the `commit=` line in your plugin-hub manifest
5. Submit a new PR to plugin-hub

## Testing Before Submission

Make sure your plugin builds successfully:
```bash
./gradlew build
```

No errors should appear. The JAR should be created in `build/libs/`.
