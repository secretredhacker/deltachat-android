/*
 * Copyright (C) 2015 Open Whisper Systems
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package org.thoughtcrime.securesms;

import static org.thoughtcrime.securesms.ConversationActivity.CHAT_ID_EXTRA;
import static org.thoughtcrime.securesms.ConversationActivity.TEXT_EXTRA;
import static org.thoughtcrime.securesms.util.ShareUtil.acquireRelayMessageContent;
import static org.thoughtcrime.securesms.util.ShareUtil.isRelayingMessageContent;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.b44t.messenger.DcContact;
import com.b44t.messenger.DcContext;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;

import org.thoughtcrime.securesms.connect.DcHelper;
import org.thoughtcrime.securesms.qr.QrActivity;
import org.thoughtcrime.securesms.qr.QrCodeHandler;
import org.thoughtcrime.securesms.util.Prefs;
import org.thoughtcrime.securesms.WebxdcStoreActivity;

import chat.delta.rpc.types.SecurejoinSource;
import chat.delta.rpc.types.SecurejoinUiPath;

/**
 * Activity container for starting a new conversation.
 *
 * @author Moxie Marlinspike
 *
 */
public class NewConversationActivity extends ContactSelectionActivity {

  private static final String TAG = NewConversationActivity.class.getSimpleName();

  @Override
  public void onCreate(Bundle bundle, boolean ready) {
    super.onCreate(bundle, ready);
    assert getSupportActionBar() != null;
    getSupportActionBar().setDisplayHomeAsUpEnabled(true);
  }

  @Override
  public void onContactSelected(int contactId) {
    if(contactId == DcContact.DC_CONTACT_ID_NEW_GROUP) {
      startActivity(new Intent(this, GroupCreateActivity.class));
    } else if(contactId == DcContact.DC_CONTACT_ID_NEW_UNENCRYPTED_GROUP) {
      Intent intent = new Intent(this, GroupCreateActivity.class);
      intent.putExtra(GroupCreateActivity.UNENCRYPTED, true);
      startActivity(intent);
    } else if(contactId == DcContact.DC_CONTACT_ID_NEW_COMMUNITY) {
      showCreateCommunityDialog();
    } else if(contactId == DcContact.DC_CONTACT_ID_NEW_POLL) {
      startActivity(new Intent(this, WebxdcStoreActivity.class));
      Toast.makeText(this, R.string.poll_opened_hint, Toast.LENGTH_LONG).show();
    } else if(contactId == DcContact.DC_CONTACT_ID_AI_CHAT) {
      showCreateAiChatDialog(false);
    } else if(contactId == DcContact.DC_CONTACT_ID_AI_AGENT) {
      showCreateAiChatDialog(true);
    } else if(contactId == DcContact.DC_CONTACT_ID_NEW_BROADCAST) {
      Intent intent = new Intent(this, GroupCreateActivity.class);
      intent.putExtra(GroupCreateActivity.CREATE_BROADCAST, true);
      startActivity(intent);
    } else if (contactId == DcContact.DC_CONTACT_ID_QR_INVITE) {
      new IntentIntegrator(this).setCaptureActivity(QrActivity.class).initiateScan();
    }
    else {
      final DcContext dcContext = DcHelper.getContext(this);
      if (dcContext.getChatIdByContactId(contactId)!=0) {
        openConversation(dcContext.getChatIdByContactId(contactId));
      } else {
        String name = dcContext.getContact(contactId).getDisplayName();
        new AlertDialog.Builder(this)
                .setMessage(getString(R.string.ask_start_chat_with, name))
                .setCancelable(true)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                  openConversation(dcContext.createChatByContactId(contactId));
                }).show();
      }
    }
  }

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);
    if (resultCode != RESULT_OK) return;

    switch (requestCode) {
      case IntentIntegrator.REQUEST_CODE:
        IntentResult scanResult = IntentIntegrator.parseActivityResult(resultCode, data);
        QrCodeHandler qrCodeHandler = new QrCodeHandler(this);
        qrCodeHandler.handleOnlySecureJoinQr(scanResult.getContents(), SecurejoinSource.Scan, SecurejoinUiPath.NewContact);
        break;
      default:
        break;
    }
  }


  private void showCreateAiChatDialog(boolean asAgent) {
    final EditText input = new EditText(this);
    input.setHint(asAgent ? R.string.ai_agent_email_hint : R.string.ai_chat_email_hint);

    new AlertDialog.Builder(this)
        .setTitle(asAgent ? R.string.menu_ai_agent : R.string.menu_ai_chat)
        .setView(input)
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(android.R.string.ok, (dialog, which) -> {
          final DcContext dcContext = DcHelper.getContext(this);
          String addr = input.getText() == null ? "" : input.getText().toString().trim();
          if (!dcContext.mayBeValidAddr(addr)) {
            Toast.makeText(this, R.string.bad_email_address, Toast.LENGTH_LONG).show();
            return;
          }

          int contactId = dcContext.lookupContactIdByAddr(addr);
          if (contactId == 0) {
            String name = asAgent ? getString(R.string.ai_agent_default_name) : getString(R.string.ai_chat_default_name);
            contactId = dcContext.createContact(name, addr);
          }
          if (contactId == 0) {
            Toast.makeText(this, R.string.ai_chat_create_failed, Toast.LENGTH_LONG).show();
            return;
          }

          int chatId = dcContext.createChatByContactId(contactId);
          if (chatId == 0) {
            Toast.makeText(this, R.string.ai_chat_create_failed, Toast.LENGTH_LONG).show();
            return;
          }
          openConversation(chatId);
        })
        .show();
  }

  private void showCreateCommunityDialog() {
    final EditText input = new EditText(this);
    input.setHint(R.string.community_name_hint);

    new AlertDialog.Builder(this)
        .setTitle(R.string.menu_new_community)
        .setView(input)
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(android.R.string.ok, (dialog, which) -> {
          final DcContext dcContext = DcHelper.getContext(this);
          String baseName = input.getText() == null ? "" : input.getText().toString().trim();
          if (baseName.isEmpty()) {
            baseName = getString(R.string.default_community_name);
          }

          int communityChatId = dcContext.createGroupChat(baseName);
          if (communityChatId == 0) {
            Toast.makeText(this, R.string.community_create_failed, Toast.LENGTH_LONG).show();
            return;
          }

          if (Prefs.isNewBroadcastAvailable(this)) {
            int announcementChatId = dcContext.createBroadcastList();
            if (announcementChatId != 0) {
              dcContext.setChatName(announcementChatId, baseName + " • " + getString(R.string.community_announcements_suffix));
            }
          }

          Toast.makeText(this, getString(R.string.community_created_hint), Toast.LENGTH_LONG).show();
          openConversation(communityChatId);
        })
        .show();
  }

  private void openConversation(int chatId) {
    Intent intent = new Intent(this, ConversationActivity.class);
    intent.putExtra(TEXT_EXTRA, getIntent().getStringExtra(TEXT_EXTRA));
    intent.setDataAndType(getIntent().getData(), getIntent().getType());

    intent.putExtra(CHAT_ID_EXTRA, chatId);
    if (isRelayingMessageContent(this)) {
      acquireRelayMessageContent(this, intent);
    }
    startActivity(intent);
    finish();
  }
}
