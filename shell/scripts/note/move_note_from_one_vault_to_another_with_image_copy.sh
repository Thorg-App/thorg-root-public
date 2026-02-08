#!/usr/bin/env bash

# Move a note and copy its assets from one vault to another.
main() {
    local SOURCE_VAULT="${1:?SOURCE_VAULT}"
    local TARGET_VAULT="${2:?TARGET_VAULT}"
    local note_path="${3:?note_path}"

    # Check if the note exists
    if [[ ! -f "$note_path" ]]; then
        echo "Error: Note file not found: $note_path"
        return 1
    fi

    # Verify the note is within the source vault
    local real_note_path
    real_note_path=$(realpath "$note_path")
    local real_source_vault
    real_source_vault=$(realpath "$SOURCE_VAULT")

    if [[ ! "$real_note_path" =~ ^"$real_source_vault"/ ]]; then
        echo "Error: Note is not within the source vault"
        echo "  Note path: $real_note_path"
        echo "  Source vault: $real_source_vault"
        return 1
    fi

    # Get the relative path of the note within the source vault
    local relative_note_path="${real_note_path#$real_source_vault/}"
    local note_dir
    note_dir=$(dirname "$real_note_path")

    echo "Moving note: $relative_note_path"
    echo "From: $SOURCE_VAULT"
    echo "To:   $TARGET_VAULT"
    echo ""

    # Extract all asset references from the note
    # Pattern: ![...](./assets/...) or ![...](assets/...)
    local assets=()
    while IFS= read -r line; do
        # Extract paths matching ![...](./assets/...) or ![...](assets/...)
        while [[ "$line" =~ \!\[[^\]]*\]\((\./)?assets/([^\)]+)\) ]]; do
            local asset_relative="assets/${BASH_REMATCH[2]}"
            assets+=("$asset_relative")
            # Remove matched pattern to find more in the same line
            line="${line#*"${BASH_REMATCH[0]}"}"
        done
    done < "$note_path"

    # Remove duplicates from assets array
    local unique_assets=()
    declare -A seen_assets
    for asset in "${assets[@]}"; do
        if [[ -z "${seen_assets[$asset]}" ]]; then
            seen_assets[$asset]=1
            unique_assets+=("$asset")
        fi
    done

    echo "Found ${#unique_assets[@]} unique asset(s) to copy"

    # --------------------------------------------------------------------------------
    # Check that destination assets don't already exist
    local existing_assets=()
    for asset in "${unique_assets[@]}"; do
        local target_asset="$TARGET_VAULT/$asset"
        if [[ -f "$target_asset" ]]; then
            existing_assets+=("$asset")
        fi
    done

    if [[ ${#existing_assets[@]} -gt 0 ]]; then
        echo "Error: ${#existing_assets[@]} asset(s) already exist in target vault:"
        for asset in "${existing_assets[@]}"; do
            echo "  - $asset"
        done
        echo ""
        throw "Note was NOT moved. Remove existing assets."
    fi

    # --------------------------------------------------------------------------------
    # Copy each asset
    local failed_assets=()
    for asset in "${unique_assets[@]}"; do
        local source_asset="$SOURCE_VAULT/$asset"
        local target_asset="$TARGET_VAULT/$asset"
        local target_asset_dir
        target_asset_dir=$(dirname "$target_asset")

        if [[ ! -f "$source_asset" ]]; then
            echo "  Warning: Asset not found: $source_asset"
            failed_assets+=("$asset")
            continue
        fi

        # Create target directory if it doesn't exist
        if [[ ! -d "$target_asset_dir" ]]; then
            mkdir -p "$target_asset_dir"
        fi

        # Copy the asset
        if cp "$source_asset" "$target_asset"; then
            echo "  Copied: $asset"
        else
            echo "  Error: Failed to copy: $asset"
            failed_assets+=("$asset")
        fi
    done

    # --------------------------------------------------------------------------------
    # Check if any assets failed to copy
    if [[ ${#failed_assets[@]} -gt 0 ]]; then
        echo ""
        echo "Error: ${#failed_assets[@]} asset(s) failed to copy:"
        for asset in "${failed_assets[@]}"; do
            echo "  - $asset"
        done
        echo ""
        throw "Note was NOT moved. Please fix the missing assets and try again."
    fi

    # All assets copied successfully, now move the note
    local target_note="$TARGET_VAULT/$relative_note_path"
    local target_note_dir
    target_note_dir=$(dirname "$target_note")

    # Create target directory if needed
    if [[ ! -d "$target_note_dir" ]]; then
        mkdir -p "$target_note_dir"
        echo "Created directory: $target_note_dir"
    fi

    # Move the note
    if mv "$note_path" "$target_note"; then
        echo ""
        echo "Successfully moved note to: [$target_note] along with copying its image to target."
        return 0
    else
        echo ""
        echo "Error: Failed to move note"
        return 1
    fi
}

main "${@}"
