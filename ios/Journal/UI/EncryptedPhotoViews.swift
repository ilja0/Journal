import SwiftUI

struct EncryptedPhotoThumbnail: View {
  let imageId: String
  var size: CGFloat = 78
  var cornerRadius: CGFloat = 14
  var onTap: () -> Void

  @State private var image: UIImage? = nil

  var body: some View {
    Button(action: onTap) {
      ZStack {
        RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
          .fill(JournalTheme.surfaceElevated)
        if let image {
          Image(uiImage: image)
            .resizable()
            .scaledToFill()
            .frame(width: size, height: size)
            .clipped()
        } else {
          Image(systemName: "photo")
            .foregroundColor(JournalTheme.textMuted)
        }
      }
      .frame(width: size, height: size)
      .clipShape(RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
      .overlay(
        RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
          .stroke(JournalTheme.surfaceHairline, lineWidth: 1)
      )
    }
    .buttonStyle(.plain)
    .task(id: imageId) {
      image = await EncryptedImageStore.shared.loadDecryptedImage(id: imageId)
    }
  }
}

struct FullScreenPhotoItem: Identifiable {
  let id: String
}

struct FullScreenPhotoSheet: View {
  let imageId: String
  var onDelete: (() -> Void)? = nil

  @Environment(\.dismiss) private var dismiss
  @State private var image: UIImage? = nil

  var body: some View {
    ZStack {
      Color.black.ignoresSafeArea()

      if let image {
        Image(uiImage: image)
          .resizable()
          .scaledToFit()
          .padding(.horizontal, 12)
      } else {
        ProgressView()
          .tint(JournalTheme.flameOrange)
      }

      VStack {
        HStack {
          Button {
            dismiss()
          } label: {
            Image(systemName: "xmark")
              .font(.system(size: 16, weight: .semibold))
              .foregroundColor(JournalTheme.textPrimary)
              .frame(width: 40, height: 40)
              .background(JournalTheme.surfaceCard.opacity(0.85))
              .clipShape(Circle())
          }

          Spacer()

          if let onDelete {
            Button {
              onDelete()
              dismiss()
            } label: {
              Image(systemName: "trash")
                .font(.system(size: 16, weight: .semibold))
                .foregroundColor(JournalTheme.dangerRed)
                .frame(width: 40, height: 40)
                .background(JournalTheme.surfaceCard.opacity(0.85))
                .clipShape(Circle())
            }
          }
        }
        .padding(.horizontal, 18)
        .padding(.top, 18)

        Spacer()
      }
    }
    .task(id: imageId) {
      image = await EncryptedImageStore.shared.loadDecryptedImage(id: imageId)
    }
  }
}
